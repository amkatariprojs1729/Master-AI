# Master AI Gemini backend

The GitHub Pages site remains the frontend. FastAPI keeps the Gemini key on the server and provides /api/tutor/chat, /api/exam/questions, and /api/studio/diagram. /api/tutor/test makes a real Gemini generation request; /api/health reports service status and whether a key is configured, but does not validate the key.

## Local setup (Windows PowerShell)

Open PowerShell in the repository's backend folder:

    Set-Location "C:\path\to\Master-AI-Integration\backend"
    py -3.14 -m venv .venv
    .\.venv\Scripts\Activate.ps1
    python -m pip install --upgrade pip
    python -m pip install -r requirements-dev.txt

If PowerShell blocks activation, run Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass in that window and activate again. Activation changes only that process.

Read the key without echoing it, then place it in the current process environment. It is not written to a file:

    $secureKey = Read-Host "Gemini API key" -AsSecureString
    $env:GEMINI_API_KEY = [System.Net.NetworkCredential]::new("", $secureKey).Password
    Remove-Variable secureKey
    $env:GEMINI_MODEL = "gemini-3.8-flash"
    $env:CORS_ORIGINS = "https://amkatariprojs1729.github.io,http://localhost:5500,http://127.0.0.1:5500"
    uvicorn app:app --reload --host 127.0.0.1 --port 8000

Keep that server terminal open. This key assignment lasts only in that PowerShell process. Do not paste the key into chat, frontend settings, source files, or a command line.

### Smoke tests (second PowerShell window)

    Set-Location "C:\path\to\Master-AI-Integration\backend"
    .\.venv\Scripts\Activate.ps1
    Invoke-RestMethod http://127.0.0.1:8000/api/health
    Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8000/api/tutor/test -ContentType "application/json" -Body "{}"
    $chat = @{ message = "Explain photosynthesis in one short sentence."; context = @{ subject = "Biology"; topic = "Photosynthesis"; teaching_mode = "Beginner Mode" } } | ConvertTo-Json -Depth 8
    Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8000/api/tutor/chat -ContentType "application/json" -Body $chat
    python .\smoke_test.py http://127.0.0.1:8000

The smoke script checks health, GitHub Pages CORS, invalid request validation, real Gemini connectivity, a tutor answer and follow-up, 25 exam questions, and diagram structure. These generation requests may use API quota. Health alone does not establish Gemini connectivity.

To test malformed JSON and missing fields over HTTP:

    try { Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8000/api/tutor/chat -ContentType "application/json" -Body '{"message":' } catch { $_.Exception.Response.StatusCode }
    try { Invoke-RestMethod -Method Post -Uri http://127.0.0.1:8000/api/tutor/chat -ContentType "application/json" -Body '{}' } catch { $_.Exception.Response.StatusCode }

These should return HTTP 422. A blank message also returns 422. Invalid key/model errors are sanitized to 502; quota/rate errors return 503. The service does not provide fake answers.

### Invalid API key check

Use a separate server process and a deliberately invalid placeholder value, never replacing a real key in a shared or deployed process. Start it on port 8001, then run this from another terminal:

    python .\smoke_test.py http://127.0.0.1:8001 --expect-invalid-key

The expected result is a real Gemini rejection mapped to HTTP 502. This needs outbound access to Google. Stop the test server and keep the real key only in the private server process.

### Run the frontend locally

From the repository root, use a third PowerShell window:

    Set-Location "C:\path\to\Master-AI-Integration"
    python -m http.server 5500

Open http://localhost:5500. In the existing API settings field, set the API base to http://127.0.0.1:8000. CORS includes both localhost origins. For production, the API URL must use HTTPS. Check tutor messages and follow-up in the UI.

## If PyPI is unreachable

A NameResolutionError resolving pypi.org means DNS/network access is unavailable; a later “no matching distribution” may only follow from that. It does not prove that the package/version is absent.

On a network-enabled Windows machine with the same Python version and architecture, download wheels:

    Set-Location "C:\path\to\Master-AI-Integration\backend"
    py -3.14 -m pip download -r requirements-dev.txt --dest .\wheelhouse

Transfer wheelhouse to the offline machine, then install without contacting PyPI:

    py -3.14 -m venv .venv
    .\.venv\Scripts\Activate.ps1
    python -m pip install --no-index --find-links .\wheelhouse -r requirements-dev.txt

If the machine also lacks internet access for Gemini, installation alone cannot enable API connectivity; run live checks from a network-enabled host.

## Deployment on Render

1. After reviewing and approving the source, connect the intended GitHub repository in Render as a new Blueprint. Render reads render.yaml.
2. Confirm Python runtime, backend root directory, pip install -r requirements.txt build command, and uvicorn app:app --host 0.0.0.0 --port $PORT start command.
3. Enter GEMINI_API_KEY only in Render's secret environment variable form. Never put it in render.yaml, GitHub, or frontend config. render.yaml pins GEMINI_MODEL to gemini-3.8-flash.
4. Deploy the backend. Check https://<render-service>.onrender.com/api/health, then POST {} to /api/tutor/test. Require a successful real response before calling Gemini validated.
5. Set the actual HTTPS service origin as window.MASTER_AI_API_BASE_URL in public api-config.js. Keep CORS_ORIGINS set to https://amkatariprojs1729.github.io.
6. Publish the frontend through GitHub Pages only after reviewing the final API URL. Test tutor, follow-up, Exam Arena questions, and diagram generation on the deployed site.

Render reads PYTHON_VERSION=3.14.10 from render.yaml. Dependencies are pinned. .gitignore excludes .env, virtual environments, and Python caches. Health check: /api/health.

## API contract

- GET /api/health: status/model and key-configured flag; never returns the key.
- POST /api/tutor/test: real Gemini connectivity test.
- POST /api/tutor/chat: message, history entries with user/model/assistant role and text, optional tutoring context; returns response and model.
- POST /api/exam/questions: subject, difficulty, topics; returns generated JSON text.
- POST /api/studio/diagram: topic; returns generated JSON text.

CORS allowlist and a basic per-peer request limit are configured in backend/app.py. Keep the frontend origin exact.

