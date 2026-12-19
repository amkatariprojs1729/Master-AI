"""FastAPI service for Master AI's server-side Gemini integrations."""

from __future__ import annotations

import logging
import os
import time
from collections import defaultdict, deque
from typing import Literal

from fastapi import FastAPI, HTTPException, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse
from google import genai
from google.genai import errors as genai_errors
from google.genai import types
from pydantic import BaseModel, Field, field_validator


logger = logging.getLogger("master_ai.gemini")
MODEL = os.getenv("GEMINI_MODEL", "gemini-3.8-flash")
DEFAULT_ORIGINS = "https://amkatariprojs1729.github.io,http://localhost:5500,http://127.0.0.1:5500"
ALLOWED_ORIGINS = [
    origin.strip().rstrip("/")
    for origin in os.getenv("CORS_ORIGINS", DEFAULT_ORIGINS).split(",")
    if origin.strip()
]
MAX_MESSAGE_CHARS = 4000
MAX_CONTEXT_CHARS = 6000
MAX_HISTORY_MESSAGES = 16
RATE_LIMIT_REQUESTS = 30
RATE_LIMIT_WINDOW_SECONDS = 60

app = FastAPI(title="Master AI API", version="1.0.0")

_request_times: dict[str, deque[float]] = defaultdict(deque)


class ChatMessage(BaseModel):
    role: Literal["user", "model", "assistant"]
    text: str = Field(min_length=1, max_length=MAX_MESSAGE_CHARS)


class TutorContext(BaseModel):
    subject: str = Field(default="", max_length=200)
    goal: str = Field(default="", max_length=500)
    topic: str = Field(default="", max_length=300)
    topic_summary: str = Field(default="", max_length=1500)
    objectives: list[str] = Field(default_factory=list, max_length=12)
    teaching_mode: str = Field(default="Deep-Learning Mode", max_length=100)
    mode_description: str = Field(default="", max_length=500)
    depth: str = Field(default="advanced", max_length=40)
    academic_level: str = Field(default="", max_length=100)
    notes: str = Field(default="", max_length=4000)


class TutorChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=MAX_MESSAGE_CHARS)
    history: list[ChatMessage] = Field(default_factory=list, max_length=MAX_HISTORY_MESSAGES)
    context: TutorContext = Field(default_factory=TutorContext)

    @field_validator("message")
    @classmethod
    def message_must_not_be_blank(cls, value: str) -> str:
        if not value.strip():
            raise ValueError("message must not be blank")
        return value.strip()


class ExamQuestionsRequest(BaseModel):
    subject: str = Field(min_length=1, max_length=200)
    difficulty: str = Field(default="Intermediate", max_length=80)
    topics: list[str] = Field(default_factory=list, max_length=30)

    @field_validator("subject", "difficulty")
    @classmethod
    def trim_required_text(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("field must not be blank")
        return value


class DiagramRequest(BaseModel):
    topic: str = Field(min_length=1, max_length=300)

    @field_validator("topic")
    @classmethod
    def trim_required_topic(cls, value: str) -> str:
        value = value.strip()
        if not value:
            raise ValueError("topic must not be blank")
        return value


def require_client() -> genai.Client:
    api_key = os.getenv("GEMINI_API_KEY", "").strip()
    if not api_key:
        raise HTTPException(
            status_code=503,
            detail="Gemini is not configured on the server. Set GEMINI_API_KEY.",
        )
    return genai.Client(api_key=api_key, http_options=types.HttpOptions(timeout=45_000))


def _rate_limit_key(request: Request) -> str:
    # Use the direct peer only. Do not trust caller-supplied X-Forwarded-For.
    return request.client.host if request.client else "unknown"


@app.middleware("http")
async def apply_rate_limit(request: Request, call_next):
    if request.url.path.startswith("/api/") and request.method == "POST":
        key = _rate_limit_key(request)
        now = time.monotonic()
        events = _request_times[key]
        while events and now - events[0] >= RATE_LIMIT_WINDOW_SECONDS:
            events.popleft()
        if len(events) >= RATE_LIMIT_REQUESTS:
            return JSONResponse(
                status_code=429,
                content={"detail": "Request limit reached. Please wait a minute and try again."},
            )
        events.append(now)
    return await call_next(request)


# Keep CORS outermost so headers are present on rate-limit and app errors.
app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=False,
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["Content-Type"],
)


def _error_response(error: Exception) -> HTTPException:
    if isinstance(error, genai_errors.APIError):
        if error.code in (400, 401, 403):
            return HTTPException(
                status_code=502,
                detail="Gemini rejected the server configuration. Check GEMINI_API_KEY, model access, and GEMINI_MODEL.",
            )
        if error.code == 429:
            return HTTPException(
                status_code=503,
                detail="Gemini rate limit or quota reached. Please retry later.",
            )
        if error.code and error.code >= 500:
            return HTTPException(status_code=502, detail="Gemini is temporarily unavailable. Please retry.")
    return HTTPException(status_code=502, detail="Gemini request failed. Check server logs and retry.")


def _generate(contents, *, system_instruction: str, json_mode: bool = False) -> str:
    client = require_client()
    try:
        config = types.GenerateContentConfig(
            system_instruction=system_instruction,
            temperature=0.55,
            max_output_tokens=1800,
            response_mime_type="application/json" if json_mode else "text/plain",
        )
        response = client.models.generate_content(model=MODEL, contents=contents, config=config)
        text = (response.text or "").strip()
        if not text:
            raise HTTPException(status_code=502, detail="Gemini returned an empty response. Please retry.")
        return text
    except HTTPException:
        raise
    except Exception as error:
        logger.error("Gemini request failed (status=%s, type=%s)", getattr(error, "code", None), type(error).__name__)
        raise _error_response(error) from error
    finally:
        client.close()


def _tutor_system_instruction(context: TutorContext) -> str:
    objectives = "; ".join(item.strip() for item in context.objectives if item.strip())
    mode = context.teaching_mode.strip()
    mode_guidance = {
        "Beginner Mode": "Start from zero, avoid unexplained jargon, use a familiar analogy, then check one foundational idea.",
        "Deep-Learning Mode": "Explain first principles, causal links, and how the idea transfers to related concepts.",
        "Socratic Mode": "Guide with one focused question or hint at a time. Do not reveal a final answer unless the learner asks.",
        "Exam Mode": "Emphasize syllabus relevance, worked methods, common distractors, time strategy, and scoring implications.",
        "Practical Mode": "Prioritize concrete applications, worked examples, and an exercise the learner can try.",
        "Revision Mode": "Use concise active recall, identify likely confusions, and finish with a quick retrieval question.",
        "Advanced Mode": "Assume strong foundations, explore edge cases, connect multiple concepts, and challenge the learner.",
    }.get(mode, context.mode_description.strip() or "Adapt the depth and pace to the learner's question.")
    depth = (context.depth or "advanced").strip().lower()
    depth_guidance = (
        "Keep the explanation crisp, bulleted, and under ~180 words unless steps require more."
        if depth == "concise"
        else "Provide thorough step-by-step depth, intuition, worked examples, and edge cases."
    )
    notes_block = f"\nLearner study notes:\n{context.notes.strip()[:2500]}" if context.notes and context.notes.strip() else ""
    return (
        "You are Sage Sol, Master AI's warm, precise, adaptive learning tutor. "
        "Teach in clear steps from the learner's current level toward mastery. Give a useful example or practical application when it helps. "
        "Ask a short guided question when it will reveal understanding. Correct misconceptions explicitly and kindly. "
        "Use conversation history to answer follow-ups without restarting or repeating what was already explained. "
        "Do not claim certainty when the subject is ambiguous; ask a clarifying question.\n\n"
        f"Learner academic track: {context.academic_level or 'not specified'}\n"
        f"Response depth: {depth} ({depth_guidance})\n"
        f"Subject or journey: {context.subject or 'not specified'}\n"
        f"Learning goal: {context.goal or 'not specified'}\n"
        f"Active topic: {context.topic or 'not specified'}\n"
        f"Topic summary: {context.topic_summary or 'not specified'}\n"
        f"Learning objectives: {objectives or 'not specified'}\n"
        f"Teaching mode: {mode}\n"
        f"Mode guidance: {mode_guidance}"
        f"{notes_block}"
    )[:MAX_CONTEXT_CHARS]


@app.get("/api/health")
def health():
    return {"status": "ok", "gemini_configured": bool(os.getenv("GEMINI_API_KEY", "").strip()), "model": MODEL}


@app.post("/api/tutor/test")
def test_gemini_connection():
    _generate(
        "Reply with OK.",
        system_instruction="You are checking Gemini connectivity. Reply with OK.",
    )
    return {"ok": True, "model": MODEL}


@app.post("/api/tutor/chat")
def tutor_chat(payload: TutorChatRequest):
    if not payload.message.strip():
        raise HTTPException(status_code=422, detail="message must not be blank")
    contents = [
        types.Content(
            role="model" if item.role == "assistant" else item.role,
            parts=[types.Part.from_text(text=item.text.strip())],
        )
        for item in payload.history
        if item.text.strip()
    ]
    contents.append(
        types.Content(role="user", parts=[types.Part.from_text(text=payload.message)])
    )
    answer = _generate(
        contents,
        system_instruction=_tutor_system_instruction(payload.context),
    )
    return {"response": answer, "model": MODEL}


@app.post("/api/exam/questions")
def generate_exam_questions(payload: ExamQuestionsRequest):
    topics = ", ".join(item.strip() for item in payload.topics if item.strip()) or "Use broad syllabus coverage."
    prompt = (
        f'Create exactly 25 distinct multiple-choice exam questions on "{payload.subject}" '
        f"at {payload.difficulty} difficulty. Topics: {topics}. Return JSON only in this schema: "
        '{"questions":[{"q":"question","options":["A","B","C","D"],"correct":0,"explain":"brief explanation"}]}. '
        "Use exactly 4 options per question and a correct index from 0 to 3."
    )
    text = _generate(
        prompt,
        system_instruction="Create accurate exam practice questions. Output valid JSON only.",
        json_mode=True,
    )
    return {"text": text, "model": MODEL}


@app.post("/api/studio/diagram")
def generate_study_diagram(payload: DiagramRequest):
    prompt = (
        f'Create a comprehensive study mind map for "{payload.topic}" with exactly 6 sections and 3 concise key points each. '
        "Return JSON only: {\"title\":string,\"subtitle\":string,\"sections\":[{\"title\":string,\"points\":[string,string,string]}]}"
    )
    text = _generate(
        prompt,
        system_instruction="Create a clear educational concept map. Output valid JSON only.",
        json_mode=True,
    )
    return {"text": text, "model": MODEL}
