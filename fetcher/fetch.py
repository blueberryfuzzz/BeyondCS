#!/usr/bin/env python3
"""
BEYOND CS automated content fetcher & AI drafter.
Reads enabled RSS/Atom sources from Firestore, extracts article text,
calls a free-tier LLM (default: Google Gemini Flash-Lite) to draft
bite-sized CS facts + mini quizzes, and stores candidates in inbox/.
Never publishes directly to facts/.
"""

import calendar
import hashlib
import json
import logging
import os
import re
import time
from datetime import datetime, timedelta, timezone
from typing import Any, Dict, List, Optional, Set, Tuple

import feedparser
import firebase_admin
import requests
import trafilatura
from firebase_admin import credentials, firestore

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
)
log = logging.getLogger("beyond-fetcher")

# Configurable limits via environment variables
MAX_NEW_PER_SOURCE = int(os.getenv("MAX_NEW_PER_SOURCE", "3"))
MAX_NEW_PER_RUN = int(os.getenv("MAX_NEW_PER_RUN", "15"))
MAX_AGE_DAYS = int(os.getenv("MAX_AGE_DAYS", "14"))
MAX_ARTICLE_CHARS = 6000
HTTP_TIMEOUT = 15
USER_AGENT = "BeyondCS-Fetcher/1.0 (+https://github.com/beyond-cs)"

# LLM provider settings (default: Google Gemini free tier)
LLM_PROVIDER = os.getenv("LLM_PROVIDER", "gemini").strip().lower()
LLM_MODEL = os.getenv("LLM_MODEL", "gemini-3.5-flash-lite").strip()
GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "").strip()
LLM_BASE_URL = os.getenv("LLM_BASE_URL", "").strip()
LLM_API_KEY = os.getenv("LLM_API_KEY", "").strip()


class QuotaExhaustedError(Exception):
    """Raised when the free LLM API returns HTTP 429."""


def init_firestore() -> firestore.Client:
    sa_json = os.getenv("FIREBASE_SERVICE_ACCOUNT", "").strip()
    if sa_json:
        cred_info = json.loads(sa_json)
        cred = credentials.Certificate(cred_info)
    else:
        cred_path = os.getenv("GOOGLE_APPLICATION_CREDENTIALS", "service-account.json")
        cred = credentials.Certificate(cred_path)
    if not firebase_admin._apps:
        firebase_admin.initialize_app(cred)
    return firestore.client()


def sha1_id(url: str) -> str:
    return hashlib.sha1(url.strip().encode("utf-8")).hexdigest()


def clean_html(raw: str) -> str:
    text = re.sub(r"<[^>]+>", " ", raw or "")
    return re.sub(r"\s+", " ", text).strip()


def load_topics(db: firestore.Client) -> List[Dict[str, str]]:
    topics = []
    for doc in db.collection("topics").where("enabled", "==", True).stream():
        data = doc.to_dict() or {}
        topics.append({"id": doc.id, "name": data.get("name", doc.id)})
    if not topics:
        topics = [
            {"id": "programming", "name": "Programming"},
            {"id": "cybersecurity", "name": "Cyber & Nets"},
            {"id": "ai_ml", "name": "AI & ML"},
            {"id": "databases_cloud", "name": "DB & Cloud"},
        ]
    return topics


def load_existing_fact_urls(db: firestore.Client) -> Set[str]:
    urls: Set[str] = set()
    for doc in db.collection("facts").select(["sourceUrl"]).stream():
        data = doc.to_dict() or {}
        u = (data.get("sourceUrl") or "").strip()
        if u:
            urls.add(u)
    return urls


def extract_article_text(url: str, fallback_summary: str) -> str:
    summary_clean = clean_html(fallback_summary)
    if len(summary_clean) >= 700:
        return summary_clean[:MAX_ARTICLE_CHARS]
    try:
        resp = requests.get(
            url,
            timeout=HTTP_TIMEOUT,
            headers={"User-Agent": USER_AGENT},
        )
        resp.raise_for_status()
        extracted = trafilatura.extract(resp.text, include_comments=False, include_tables=False)
        if extracted and len(extracted.strip()) > len(summary_clean):
            return extracted.strip()[:MAX_ARTICLE_CHARS]
    except Exception as exc:
        log.warning("Could not extract full page for %s: %s", url, exc)
    return summary_clean[:MAX_ARTICLE_CHARS]


def build_prompt(
    title: str,
    url: str,
    article_text: str,
    topics: List[Dict[str, str]],
) -> str:
    topics_desc = ", ".join(f'"{t["id"]}" ({t["name"]})' for t in topics)
    return f"""You are an editor for BEYOND CS, a bite-sized knowledge app for CS/IT university students.

Turn the article below into ONE engaging, accurate micro-fact and ONE 4-option multiple-choice quiz.

Existing topic IDs: {topics_desc}

Source title: {title}
Source URL: {url}
Article text:
\"\"\"
{article_text}
\"\"\"

STRICT RULES:
1. Return ONLY valid JSON matching the exact schema below. Do NOT include markdown code fences.
2. Write the fact body completely in your OWN WORDS (never copy sentences verbatim from the article).
3. Body must be 2 to 4 short sentences in a friendly, curious tone for CS/IT students, with ONE key term wrapped in **bold**.
4. Use ONLY information explicitly present in the provided text. Never invent numbers, dates, or claims. If the text is too thin or vague, set "aiConfidence": "low".
5. Choose the single best existing topic ID for "topic". If none fits well, pick the closest existing ID and propose a short new topic name in "suggestedNewTopic" (otherwise "").
6. Quiz must have 1 clear question, exactly 4 distinct options, "correctIndex" (0-3), and a short 1-2 sentence explanation.
7. "difficulty" must be an integer 1, 2, or 3. "readMinutes" must be integer 1 or 2. "emoji" must be 1 fitting emoji.

JSON SCHEMA:
{{
  "title": "Short punchy title (max 70 chars)",
  "body": "2-4 short sentences with **one bold key term**.",
  "topic": "one_existing_topic_id",
  "suggestedNewTopic": "",
  "difficulty": 1,
  "emoji": "💡",
  "readMinutes": 1,
  "aiConfidence": "high",
  "quiz": {{
    "question": "Short question?",
    "options": ["Option A", "Option B", "Option C", "Option D"],
    "correctIndex": 0,
    "explanation": "Brief reason why the correct answer works."
  }}
}}"""


def call_llm(prompt: str) -> str:
    """
    Pluggable free-tier LLM caller.
    Supports:
      - LLM_PROVIDER=gemini (Google AI Studio REST API, default gemini-3.5-flash-lite)
      - LLM_PROVIDER=openai_compat (Groq, OpenRouter, etc. via LLM_BASE_URL + LLM_API_KEY)
    """
    if LLM_PROVIDER == "gemini":
        if not GEMINI_API_KEY:
            raise QuotaExhaustedError("GEMINI_API_KEY is not set.")
        endpoint = (
            f"https://generativelanguage.googleapis.com/v1beta/models/"
            f"{LLM_MODEL}:generateContent?key={GEMINI_API_KEY}"
        )
        payload = {
            "contents": [{"parts": [{"text": prompt}]}],
            "generationConfig": {
                "temperature": 0.35,
                "responseMimeType": "application/json",
            },
        }
        headers = {"Content-Type": "application/json"}
    elif LLM_PROVIDER == "openai_compat":
        if not LLM_BASE_URL or not LLM_API_KEY:
            raise QuotaExhaustedError("LLM_BASE_URL or LLM_API_KEY is not set.")
        endpoint = LLM_BASE_URL
        payload = {
            "model": LLM_MODEL,
            "messages": [{"role": "user", "content": prompt}],
            "temperature": 0.35,
        }
        headers = {
            "Content-Type": "application/json",
            "Authorization": f"Bearer {LLM_API_KEY}",
        }
    else:
        raise ValueError(f"Unsupported LLM_PROVIDER: {LLM_PROVIDER}")

    # Retry transient errors with exponential backoff
    for attempt in range(3):
        resp = requests.post(endpoint, headers=headers, json=payload, timeout=30)
        if resp.status_code == 429:
            raise QuotaExhaustedError("HTTP 429: Free LLM quota exceeded.")
        if resp.status_code >= 500 and attempt < 2:
            time.sleep(2 ** (attempt + 1))
            continue
        resp.raise_for_status()
        data = resp.json()
        if LLM_PROVIDER == "gemini":
            return data["candidates"][0]["content"]["parts"][0]["text"]
        return data["choices"][0]["message"]["content"]

    raise RuntimeError("LLM call failed after retries.")


def parse_and_validate_draft(raw_text: str, valid_topic_ids: Set[str]) -> Dict[str, Any]:
    cleaned = raw_text.strip()
    cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
    cleaned = re.sub(r"\s*```$", "", cleaned)
    draft = json.loads(cleaned)

    title = str(draft.get("title", "")).strip()
    body = str(draft.get("body", "")).strip()
    topic = str(draft.get("topic", "")).strip()
    if not title or len(body) < 30 or len(body) > 900:
        raise ValueError("Draft title/body out of valid bounds.")
    if topic not in valid_topic_ids:
        topic = next(iter(valid_topic_ids))

    difficulty = max(1, min(3, int(draft.get("difficulty", 1))))
    read_minutes = max(1, min(5, int(draft.get("readMinutes", 1))))
    emoji = str(draft.get("emoji", "💡")).strip() or "💡"
    conf = str(draft.get("aiConfidence", "medium")).lower()
    if conf not in ("high", "medium", "low"):
        conf = "medium"

    quiz = draft.get("quiz") or {}
    q_text = str(quiz.get("question", "")).strip()
    options = quiz.get("options") or []
    correct_idx = int(quiz.get("correctIndex", 0))
    explanation = str(quiz.get("explanation", "")).strip()

    if not q_text or not isinstance(options, list) or len(options) != 4 or not (0 <= correct_idx <= 3):
        raise ValueError("Draft quiz failed schema validation.")

    return {
        "title": title[:100],
        "body": body,
        "topic": topic,
        "suggestedNewTopic": str(draft.get("suggestedNewTopic", "")).strip()[:40],
        "difficulty": difficulty,
        "emoji": emoji[:4],
        "readMinutes": read_minutes,
        "aiConfidence": conf,
        "quiz": {
            "question": q_text,
            "options": [str(o).strip() for o in options],
            "correctIndex": correct_idx,
            "explanation": explanation,
        },
    }


def generate_draft_with_retry(
    title: str,
    url: str,
    article_text: str,
    topics: List[Dict[str, str]],
) -> Optional[Dict[str, Any]]:
    valid_ids = {t["id"] for t in topics}
    prompt = build_prompt(title, url, article_text, topics)
    for attempt in range(2):
        try:
            raw = call_llm(prompt)
            return parse_and_validate_draft(raw, valid_ids)
        except QuotaExhaustedError:
            raise
        except Exception as exc:
            log.warning("Invalid AI output (attempt %d): %s", attempt + 1, exc)
    return None


def entry_is_recent(entry: Any, cutoff: datetime) -> bool:
    parsed_time = getattr(entry, "published_parsed", None) or getattr(entry, "updated_parsed", None)
    if not parsed_time:
        return True
    dt = datetime.fromtimestamp(calendar.timegm(parsed_time), tz=timezone.utc)
    return dt >= cutoff


def process_requested_drafts(
    db: firestore.Client,
    topics: List[Dict[str, str]],
    ai_active: bool,
    stats: Dict[str, int],
) -> bool:
    """Drafts links manually pasted by the owner into Admin -> Add -> Queue Link."""
    if not ai_active:
        return False

    query = db.collection("inbox").where("requestedDraft", "==", True).limit(10)
    for doc in query.stream():
        data = doc.to_dict() or {}
        if data.get("draft"):
            doc.reference.update({"requestedDraft": False})
            continue
        url = data.get("sourceUrl", "")
        if not url:
            continue
        log.info("Processing requested draft: %s", url)
        text = extract_article_text(url, data.get("summary", ""))
        if len(text) < 60:
            doc.reference.update({"requestedDraft": False})
            continue
        try:
            draft = generate_draft_with_retry(data.get("title", url), url, text, topics)
            updates: Dict[str, Any] = {
                "requestedDraft": False,
                "summary": text[:280],
            }
            if draft:
                updates["draft"] = draft
                updates["title"] = draft["title"]
                stats["drafted"] += 1
            else:
                stats["no_draft"] += 1
            doc.reference.update(updates)
        except QuotaExhaustedError as exc:
            log.warning("Quota hit while processing requested draft: %s", exc)
            return False
    return True


def main() -> None:
    db = init_firestore()
    topics = load_topics(db)
    existing_fact_urls = load_existing_fact_urls(db)

    stats = {
        "fetched": 0,
        "drafted": 0,
        "no_draft": 0,
        "skipped_duplicates": 0,
        "errors": 0,
    }

    ai_active = bool(GEMINI_API_KEY) if LLM_PROVIDER == "gemini" else bool(LLM_API_KEY)
    if not ai_active:
        log.warning("No LLM API key found; candidates will be saved without AI drafts.")

    ai_active = process_requested_drafts(db, topics, ai_active, stats)

    cutoff = datetime.now(timezone.utc) - timedelta(days=MAX_AGE_DAYS)
    sources = list(db.collection("sources").where("enabled", "==", True).stream())
    log.info("Loaded %d enabled sources.", len(sources))

    total_new = 0
    for src_doc in sources:
        if total_new >= MAX_NEW_PER_RUN:
            log.info("Reached MAX_NEW_PER_RUN=%d, stopping.", MAX_NEW_PER_RUN)
            break

        src = src_doc.to_dict() or {}
        feed_url = (src.get("feedUrl") or "").strip()
        src_name = src.get("name", "Unknown")
        src_topic = src.get("topic", "programming")

        try:
            resp = requests.get(
                feed_url,
                timeout=HTTP_TIMEOUT,
                headers={"User-Agent": USER_AGENT},
            )
            resp.raise_for_status()
            parsed = feedparser.parse(resp.content)
            if parsed.bozo and not parsed.entries:
                raise ValueError(f"Malformed feed: {parsed.bozo_exception}")
        except Exception as exc:
            log.error("Source '%s' failed: %s", src_name, exc)
            src_doc.reference.update({"lastError": str(exc)[:300]})
            stats["errors"] += 1
            continue

        new_from_source = 0
        for entry in parsed.entries:
            if total_new >= MAX_NEW_PER_RUN or new_from_source >= MAX_NEW_PER_SOURCE:
                break

            link = (getattr(entry, "link", "") or "").strip()
            if not link:
                continue
            if not entry_is_recent(entry, cutoff):
                continue

            doc_id = sha1_id(link)
            inbox_ref = db.collection("inbox").document(doc_id)

            if link in existing_fact_urls or inbox_ref.get().exists:
                stats["skipped_duplicates"] += 1
                continue

            raw_title = clean_html(getattr(entry, "title", "Untitled"))[:160]
            raw_summary = getattr(entry, "summary", "") or getattr(entry, "description", "")
            article_text = extract_article_text(link, raw_summary)
            short_summary = clean_html(raw_summary or article_text)[:280]

            draft = None
            if ai_active and len(article_text) >= 60:
                try:
                    draft = generate_draft_with_retry(raw_title, link, article_text, topics)
                except QuotaExhaustedError as exc:
                    log.warning("Stopping AI calls for this run: %s", exc)
                    ai_active = False

            inbox_payload: Dict[str, Any] = {
                "title": raw_title,
                "summary": short_summary,
                "sourceName": src_name,
                "sourceUrl": link,
                "sourceTopic": src_topic,
                "fetchedAt": firestore.SERVER_TIMESTAMP,
                "status": "pending",
                "requestedDraft": False,
            }
            if draft:
                inbox_payload["draft"] = draft
                stats["drafted"] += 1
            else:
                stats["no_draft"] += 1

            inbox_ref.set(inbox_payload)
            existing_fact_urls.add(link)
            stats["fetched"] += 1
            new_from_source += 1
            total_new += 1

        src_doc.reference.update({
            "lastFetchedAt": firestore.SERVER_TIMESTAMP,
            "lastError": "",
        })

    log.info(
        "RUN COMPLETE -> fetched=%d | drafted=%d | no_draft=%d | skipped_duplicates=%d | errors=%d",
        stats["fetched"],
        stats["drafted"],
        stats["no_draft"],
        stats["skipped_duplicates"],
        stats["errors"],
    )


if __name__ == "__main__":
    main()
