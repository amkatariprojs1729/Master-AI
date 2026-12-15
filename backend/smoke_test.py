"""Live smoke tests; Gemini calls go to the configured backend and Google API."""

from __future__ import annotations

import argparse
import json
import sys
from json import JSONDecodeError
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


def request(base: str, path: str, payload: dict | None = None, origin: str | None = None):
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    headers = {"Content-Type": "application/json"}
    if origin:
        headers["Origin"] = origin
    req = Request(
        base.rstrip("/") + path,
        data=data,
        headers=headers,
        method="GET" if payload is None else "POST",
    )
    try:
        with urlopen(req, timeout=90) as response:
            return response.status, json.loads(response.read().decode("utf-8")), response.headers
    except HTTPError as error:
        body = error.read().decode("utf-8", errors="replace")
        try:
            data = json.loads(body)
        except JSONDecodeError:
            data = {"detail": body}
        return error.code, data, error.headers
    except URLError as error:
        raise RuntimeError(f"Could not reach {base}: {error.reason}") from error


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("base_url", help="Deployed API URL, for example https://master-ai-api.onrender.com")
    parser.add_argument(
        "--expect-invalid-key",
        action="store_true",
        help="Expect /api/tutor/test to reject the server's current invalid GEMINI_API_KEY (HTTP 502).",
    )
    args = parser.parse_args()
    base = args.base_url.rstrip("/")
    failures = 0

    def check(name: str, passed: bool, detail: str = ""):
        nonlocal failures
        print(f"{'PASS' if passed else 'FAIL'} {name}{(': ' + detail) if detail else ''}")
        if not passed:
            failures += 1

    pages_origin = "https://amkatariprojs1729.github.io"
    status, health, headers = request(base, "/api/health", origin=pages_origin)
    check("health check", status == 200 and health.get("status") == "ok", json.dumps(health))
    check("GitHub Pages CORS", headers.get("Access-Control-Allow-Origin") == pages_origin)

    status, invalid, invalid_headers = request(base, "/api/tutor/chat", {"message": "   "}, origin=pages_origin)
    check("request validation", status == 422, f"HTTP {status}")
    check("CORS on validation errors", invalid_headers.get("Access-Control-Allow-Origin") == pages_origin)

    if args.expect_invalid_key:
        status, result, result_headers = request(base, "/api/tutor/test", {}, origin=pages_origin)
        check("invalid server API key rejected", status == 502, f"HTTP {status}: {result}")
        check("CORS on Gemini errors", result_headers.get("Access-Control-Allow-Origin") == pages_origin)
    else:
        status, result, result_headers = request(base, "/api/tutor/test", {}, origin=pages_origin)
        if status == 503 and not health.get("gemini_configured"):
            print("SKIP Gemini connectivity and chat: server has no GEMINI_API_KEY")
            return 1
        check("Gemini connectivity", status == 200 and result.get("ok") is True, f"HTTP {status}: {result}")
        check("CORS on Gemini connection", result_headers.get("Access-Control-Allow-Origin") == pages_origin)
        if status == 200:
            first_status, first, _ = request(
                base,
                "/api/tutor/chat",
                {
                    "message": "Explain photosynthesis in one short sentence.",
                    "context": {"subject": "Biology", "topic": "Photosynthesis", "teaching_mode": "Beginner Mode"},
                },
            )
            check("AI Tutor message", first_status == 200 and bool(first.get("response")), f"HTTP {first_status}")
            if first_status == 200:
                second_status, second, _ = request(
                    base,
                    "/api/tutor/chat",
                    {
                        "message": "What does the word chlorophyll mean in that explanation?",
                        "history": [
                            {"role": "user", "text": "Explain photosynthesis in one short sentence."},
                            {"role": "model", "text": first["response"]},
                        ],
                        "context": {"subject": "Biology", "topic": "Photosynthesis", "teaching_mode": "Beginner Mode"},
                    },
                )
                check("multi-turn follow-up", second_status == 200 and bool(second.get("response")), f"HTTP {second_status}")

            exam_status, exam, _ = request(
                base,
                "/api/exam/questions",
                {"subject": "Biology", "difficulty": "Beginner", "topics": ["Photosynthesis"]},
                origin=pages_origin,
            )
            try:
                questions = json.loads(exam.get("text") or "{}").get("questions", [])
            except JSONDecodeError:
                questions = []
            check("Exam question endpoint", exam_status == 200 and len(questions) == 25, f"HTTP {exam_status}; count={len(questions)}")

            diagram_status, diagram, _ = request(
                base,
                "/api/studio/diagram",
                {"topic": "Photosynthesis"},
                origin=pages_origin,
            )
            try:
                diagram_data = json.loads(diagram.get("text") or "{}")
            except JSONDecodeError:
                diagram_data = {}
            check("Diagram endpoint", diagram_status == 200 and len(diagram_data.get("sections", [])) >= 4, f"HTTP {diagram_status}")

    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
