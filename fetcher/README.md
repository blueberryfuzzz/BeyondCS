BEYOND CS Fetcher
Runs on a GitHub Actions schedule (or manually) to pull RSS/Atom feeds from Firestore sources/, draft bitesized facts + mini quizzes via a free-tier LLM, and place them in inbox/ for owner approval.
Environment Variables
| Variable | Default | Purpose |
|---|---|---|
| FIREBASE_SERVICE_ACCOUNT | *(required)* | Full JSON content of your Firebase Admin service account |
| GEMINI_API_KEY | *(required for Gemini)* | Free API key from Google AI Studio |
| LLM_PROVIDER | gemini | gemini or openai_compat (Groq / OpenRouter) |
| LLM_MODEL | gemini-3.5-flash-lite | Any free-tier Flash-Lite model or OpenAI-compatible model |
| MAX_NEW_PER_SOURCE | 3 | Max candidates imported per feed per run |
| MAX_NEW_PER_RUN | 15 | Global cap per run to stay well inside free quotas |
| MAX_AGE_DAYS | 14 | Ignore older RSS entries |
Switching to Groq or OpenRouter
Change env vars in .github/workflows/fetch.yml:
 LLM_PROVIDER: openai_compat
 LLM_BASE_URL: https://api.groq.com/openai/v1/chat/completions (or OpenRouter's URL)
 LLM_MODEL: e.g. llama-3.1-8b-instant
 LLM_API_KEY: ${{ secrets.GROQ_API_KEY }}
Local Test
cd fetcher
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
export GOOGLE_APPLICATION_CREDENTIALS=../service-account.json
export GEMINI_API_KEY=your_key_here
python fetch.py
