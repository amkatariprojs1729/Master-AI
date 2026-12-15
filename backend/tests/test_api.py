import sys
from pathlib import Path

import pytest
from fastapi import HTTPException
from google.genai import errors as genai_errors
from pydantic import ValidationError
from google.genai import types

# The repository has an Android `app/` directory; ensure this resolves to backend/app.py.
BACKEND_DIR = Path(__file__).resolve().parents[1]
PROJECT_ROOT = BACKEND_DIR.parent
sys.path.insert(0, str(BACKEND_DIR))
import app as api


def test_all_expected_routes_are_registered():
    routes = {(method, route.path) for route in api.app.routes for method in getattr(route, "methods", set())}
    assert ("GET", "/api/health") in routes
    assert ("POST", "/api/tutor/test") in routes
    assert ("POST", "/api/tutor/chat") in routes
    assert ("POST", "/api/exam/questions") in routes
    assert ("POST", "/api/studio/diagram") in routes


@pytest.mark.parametrize(
    "payload",
    [
        {"message": "   "},
        {"message": "x" * 4001},
        {"message": 12},
        {"message": "Explain", "history": [{"role": "system", "text": "unexpected role"}]},
    ],
)
def test_tutor_rejects_blank_oversized_and_malformed_messages(payload):
    with pytest.raises(ValidationError):
        api.TutorChatRequest.model_validate(payload)


@pytest.mark.parametrize(
    ("model", "payload"),
    [
        (api.ExamQuestionsRequest, {"subject": "  "}),
        (api.ExamQuestionsRequest, {"subject": 123}),
        (api.DiagramRequest, {"topic": "  "}),
        (api.DiagramRequest, {"topic": None}),
    ],
)
def test_exam_and_diagram_reject_blank_or_malformed_requests(model, payload):
    with pytest.raises(ValidationError):
        model.model_validate(payload)


def test_gemini_content_and_config_match_sdk_types():
    content = types.Content(role="user", parts=[types.Part.from_text(text="Explain fractions")])
    config = types.GenerateContentConfig(
        system_instruction="Teach step by step.",
        temperature=0.55,
        max_output_tokens=1800,
        response_mime_type="text/plain",
    )
    json_config = types.GenerateContentConfig(response_mime_type="application/json")
    assert content.role == "user"
    assert config.system_instruction == "Teach step by step."
    assert json_config.response_mime_type == "application/json"


def test_model_configuration_and_server_secret_handling(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    assert api.MODEL == "gemini-3.8-flash"
    with pytest.raises(HTTPException) as missing_key:
        api.require_client()
    assert missing_key.value.status_code == 503
    assert "GEMINI_API_KEY" in missing_key.value.detail


def test_all_gemini_endpoints_fail_closed_without_server_key(monkeypatch):
    monkeypatch.delenv("GEMINI_API_KEY", raising=False)
    endpoints = [
        lambda: api.test_gemini_connection(),
        lambda: api.tutor_chat(api.TutorChatRequest(message="Explain photosynthesis")),
        lambda: api.generate_exam_questions(api.ExamQuestionsRequest(subject="Biology")),
        lambda: api.generate_study_diagram(api.DiagramRequest(topic="Cell structure")),
    ]
    for endpoint in endpoints:
        with pytest.raises(HTTPException) as error:
            endpoint()
        assert error.value.status_code == 503


def test_github_pages_cors_is_outermost_and_credentials_are_disabled():
    cors = api.app.user_middleware[0]
    assert cors.cls.__name__ == "CORSMiddleware"
    assert "https://amkatariprojs1729.github.io" in cors.kwargs["allow_origins"]
    assert cors.kwargs["allow_credentials"] is False


def test_unexpected_gemini_errors_are_sanitized():
    error = api._error_response(RuntimeError("private upstream detail"))
    assert error.status_code == 502
    assert "private upstream detail" not in error.detail


@pytest.mark.parametrize(
    ("upstream_status", "expected_status"),
    [(400, 502), (401, 502), (403, 502), (429, 503), (503, 502)],
)
def test_gemini_api_errors_map_to_safe_http_errors(upstream_status, expected_status):
    error = genai_errors.APIError(upstream_status, {"error": {"message": "upstream detail"}})
    result = api._error_response(error)
    assert result.status_code == expected_status
    assert "upstream detail" not in result.detail


def test_frontend_uses_backend_and_never_calls_gemini_directly():
    html = (PROJECT_ROOT / "index.html").read_text(encoding="utf-8")
    config = (PROJECT_ROOT / "api-config.js").read_text(encoding="utf-8")
    assert "/api/tutor/chat" in html
    assert "/api/exam/questions" in html
    assert "/api/studio/diagram" in html
    assert "generativelanguage.googleapis.com" not in html
    assert "callGeminiRaw" not in html
    assert "localStorage.setItem(API_KEY_STORAGE" not in html
    assert "YOUR-BACKEND-HOST" in config


def test_render_declares_backend_secret_and_python_runtime():
    render_config = (PROJECT_ROOT / "render.yaml").read_text(encoding="utf-8")
    gitignore = (PROJECT_ROOT / ".gitignore").read_text(encoding="utf-8")
    assert 'value: "3.14.10"' in render_config
    assert "GEMINI_API_KEY" in render_config
    assert "sync: false" in render_config
    assert ".env" in gitignore
