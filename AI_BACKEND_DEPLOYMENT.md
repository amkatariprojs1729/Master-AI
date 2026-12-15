# Gemini backend deployment

Master AI's GitHub Pages site remains the frontend. Its FastAPI/Gemini service and deployment steps are documented in [backend/README.md](backend/README.md).

Before publishing the frontend, set the public API base URL in [api-config.js](api-config.js). Put `GEMINI_API_KEY` only in the backend host's secret environment settings.
