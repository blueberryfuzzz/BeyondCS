BEYOND CS — Owner & AI Pipeline Setup Guide
Follow these exact steps in order to enable the owner-only Admin studio and automated AI content pipeline
on the 100% free tier.
(a) Create your `admins/{uid}` document in Firebase Console
1. Run the Android app and sign in (or sign up) with your owner email account.
2. Open Firebase Console -> Authentication -> Users and copy your User UID.
3. Open Firestore Database -> Data -> Start collection:
    Collection ID: admins
    Document ID: paste your User UID
    Field: createdAt | Type: timestamp | Value: *now*
    Click Save.
4. Open Firestore Database -> Rules, paste the updated firestore.rules from this repo, and click Publish.
5. Restart the app — an Admin tab now appears in your bottom navigation bar! (Other users will never see
   it.)
   (b) Create a Firebase Service Account & add `FIREBASE_SERVICE_ACCOUNT`
1. In Firebase Console, click the Gear icon -> Project settings -> Service accounts.
2. Click Generate new private key -> Generate key (downloads a .json file).
    Never commit this file to GitHub (.gitignore already blocks it).
3. Open your GitHub repository -> Settings -> Secrets and variables -> Actions -> New repository secret:
    Name: FIREBASE_SERVICE_ACCOUNT
    Secret: paste the entire contents of the downloaded .json file.
   (c) Get a free Gemini API key & add `GEMINI_API_KEY`
1. Go to Google AI Studio (https://aistudio.google.com) and sign in with a personal Google account (no credit
   card / no billing account needed for the free tier).
2. Click Get API key -> Create API key.
3. In GitHub Settings -> Secrets and variables -> Actions -> New repository secret:
    Name: GEMINI_API_KEY
    Secret: paste your Gemini API key.
   (d) Push the repository to GitHub
   git add .
   git commit -m "Add Admin Studio and AI RSS fetcher"
   git push origin main
   Ensure .github/workflows/fetch.yml is on your default branch (main).
   (e) Import starter Topics and RSS Sources
   Open the app -> tap Admin -> Topics -> tap Seed 4 default topics.
   (You can also add/edit/reorder topics here anytime and the user Feed & Profile chips update automatically.)
   Tap Admin -> Sources -> tap Seed 12 starter RSS feeds.
   (All 12 feeds from fetcher/seed_sources.json are added. Check lastError after the first run to confirm every
   URL is healthy.)
   (f) Run the one-time migration for your existing 30 facts
   Still in Admin -> Sources, tap Migrate existing facts -> published.
   A toast confirms how many existing facts were updated with status: "published", origin: "seed", and
   publishedAt.
   Create the 3 Firestore composite indexes if prompted in Android Studio Logcat (just click the direct link in
   the FAILED_PRECONDITION log message and click Create Index):
   facts: status (ASC) + createdAt (DESC)
   topics: enabled (ASC) + order (ASC)
   inbox: status (ASC) + fetchedAt (DESC)
   (g) Trigger the GitHub Actions workflow manually & check Inbox
   Open your GitHub repo -> Actions tab -> click Fetch & AI Draft CS Facts -> click Run workflow.
   Wait ~30–60 seconds for the green checkmark and inspect the job logs to see the summary (fetched / drafted /
   skipped_duplicates / errors).
   Open the app -> Admin -> Inbox and pull to refresh. Your AI-drafted cards + quizzes are waiting!
   (h) End-to-end test checklist
   Approve with swipe: Swipe an Inbox card right -> card disappears, Inbox badge decrements, 5-sec UNDO
   Snackbar shows.
   Verify user Feed: Switch to Feed tab -> pull to refresh -> the newly approved fact appears with its pastel
   topic card, "Source: ...", and attached quiz after tapping Got it.
   Edit before publishing: Tap an Inbox card -> adjust title/body/quiz -> tap Publish.
   Paste-a-link AI queue: Go to Admin -> Add -> paste an article URL under Queue Link for AI -> run the GitHub
   workflow again -> verify it returns drafted in Inbox.
   Non-admin security check: Log out and create a second normal user account -> confirm the Admin tab does not
   exist in the bottom bar.
   (i) Free-tier limits & how to adjust
   Firebase Spark (free) plan: 50,000 document reads/day and 20,000 writes/day — plenty for personal & student
   usage.
   Google AI Studio (free tier): Free Flash-Lite usage (gemini-3.5-flash-lite) has per-minute (RPM) and daily
   (RPD) limits per project.
   GitHub Actions: 2,000 free minutes/month on private repos (unlimited on public repos); each fetcher run
   takes <1 minute.
   If you hit HTTP 429 quota limits: fetch.py automatically stops AI calls for that run and still saves
   remaining candidates without drafts. To reduce usage, edit .github/workflows/fetch.yml and lower
   MAX_NEW_PER_RUN (e.g. from "15" to "5") or reduce the cron schedule to once per day (0 8 * * *).
