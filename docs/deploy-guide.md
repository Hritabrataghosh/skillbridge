# Deploy SkillBridge — GitHub → Vercel / Render

## 0. Read this first (the part that decides the architecture)

SkillBridge is **not** a Node app. The UI is React, but the brain is a **Java 21 HTTP server** with the MongoDB
driver in `lib/` and an in-memory session map. Vercel runs Node/Python/Go/Ruby functions on a **read-only,
ephemeral filesystem** — it cannot compile or run this Java process, and it has no MongoDB.

| Piece | Vercel | Render / Railway / Fly.io (Docker) | Your laptop |
|---|---|---|---|
| React UI (`web/dist`) | ✅ static hosting, perfect fit | ✅ served by the Java server | ✅ |
| Java API (`ApiServer`) | ❌ not supported | ✅ runs the container | ✅ |
| MongoDB | ❌ (use Atlas) | ❌ (use Atlas) | ✅ local mongod |
| `data/*.txt` writes | ❌ immutable | ⚠️ wiped on redeploy | ✅ |

So there are two working setups:

**A — Recommended: one Render web service (Docker).** Java API *and* UI on one URL, no CORS, no split config.
Files already in the repo: `Dockerfile`, `.dockerignore`, `render.yaml`.

**B — Vercel UI + Render API.** Same API as A, plus the React bundle on Vercel with
`VITE_API_BASE=https://your-api.onrender.com`. Good if you specifically want a `*.vercel.app` link — the API
must still live on Render. Files: `web/vercel.json`, `VITE_API_BASE` support in `web/src/api.js`

**C — Vercel only.** Possible but the app is broken: you get the login screen and every request fails.
Don't demo this.

Whichever you pick, **MongoDB must be Atlas** (cloud) — `mongodb://localhost:27017` is your machine only.

---

## 1. MongoDB Atlas (free, 5 minutes)

1. <https://cloud.mongodb.com> → sign in → **Build a Database** → **M0 Free** → any region near you (`Mumbai / ap-south-1`).
2. **Database Access** → *Add New Database User* → username `skillbridge`, password: generate & copy it (no `@ : / ?` characters).
3. **Network Access** → *Add IP Address* → **Allow access from anywhere** (`0.0.0.0/0`). Render's egress IPs are dynamic, so this is required.
4. **Connect** → *Drivers* → copy the string and put your password in it:

```
mongodb+srv://skillbridge:<password>@cluster0.xxxxx.mongodb.net/?retryWrites=true&w=majority
```

That single string is `MONGODB_URI` everywhere below. The app creates the `skillbridge` database, its five
collections and the unique email index on first boot — you create nothing by hand.

> Atlas credentials are secrets. Never commit them, never paste them into the repo, never screenshot them.

---

## 2. Push to GitHub

You already created `https://github.com/Hritabrataghosh/skillbridge`. In PowerShell:

```powershell
cd C:\Users\lordhri\Downloads\skillbridge

git init
git branch -M main
git remote add origin https://github.com/Hritabrataghosh/skillbridge.git

git add .
git status --short          # sanity check BEFORE committing
```

**Look at that output.** You should *not* see `web/node_modules/…`, `out/…`, `data/users.txt` or `data/auth.log`
— `.gitignore` already excludes them (hashes + sign-in logs don't belong in git). You *should* see `Dockerfile`,
`render.yaml`, `lib/*.jar`, `web/src/…`, `docs/…`.

```powershell
git commit -m "SkillBridge: Java core, REST API, React UI, MongoDB auth + audit trail"
git push -u origin main
```

If the repo was created **with** a README/LICENSE, the first push is rejected — do this once, then push:

```powershell
git pull --rebase origin main
git push -u origin main
```

Auth prompts: GitHub no longer accepts a password on the command line — use **Git Credential Manager**
(the popup Windows shows) or a **Personal Access Token** as the password (`repo` scope).
Check the result: refresh the repo page — you should see ~120 files and **no** `node_modules`.

---

## 3A. Render — the recommended deploy (API + UI together)

1. <https://render.com> → sign in with GitHub → **New +** → **Blueprint** (uses `render.yaml`) *or* **Web Service** → pick the `skillbridge` repo.
2. Settings if you pick *Web Service* manually:
   * **Runtime**: Docker
   * **Dockerfile path**: `./Dockerfile`
   * **Instance type**: Free
   * **Health check path**: `/api/health`
3. **Environment variables** — add `MONGODB_URI` with your Atlas string. `render.yaml` already sets:

   | Key | Value | Why |
   |---|---|---|
   | `MONGODB_URI` | `mongodb+srv://…` | Atlas connection |
   | `SKILLBRIDGE_USER_STORE` | `mongo` | fail loudly instead of an ephemeral file |
   | `SKILLBRIDGE_DATA_STORE` | `mongo` | students/postings/applications in Atlas |
   | `SKILLBRIDGE_AUDIT_STORE` | `mongo` | sign-in audit stays in Atlas |

4. **Create Web Service** → watch the build log:
   ```
   Step 1/1 : FROM eclipse-temurin:21-jdk   → javac …
   npm ci && npm run build                  → ✓ built in ~1s
   ==> Running 'java -cp out:lib/* com.skillbridge.web.ApiServer 8080'
     user store      : MongoDB at mongodb+srv://…
     data mirror     : MongoDB skillbridge (students, opportunities, applications)
     audit trail     : MongoDB skillbridge.authlog
   ```
5. Open the URL Render gives you (`https://skillbridge-xxxx.onrender.com`) → the login screen → sign in with
   `tpo@skillbridge.edu / TPO-9001` (the 4 demo accounts are seeded onto Atlas the first time, because the
   `users` collection is empty).

That's it — one link, and Compass (via **Connect → Atlas cluster**) shows the same 5 collections in the cloud.

## 3B. Vercel — UI only (optional, if you want the `*.vercel.app` link)

The API still runs on Render (step 3A). Then:

1. <https://vercel.com/new> → import `skillbridge`.
2. **Root Directory**: `web` ← important, `package.json` lives there.
3. **Framework preset**: Vite (auto-detected) · Build `npm run build` · Output `dist`
   (`web/vercel.json` already carries these, plus an SPA rewrite).
4. **Environment Variables** → `VITE_API_BASE` = `https://skillbridge-xxxx.onrender.com` (no trailing slash) → add to Production **and** Preview.
5. **Deploy** → open the `*.vercel.app` URL → log in. The UI now calls the Render API cross-origin; the Java
   server already answers `OPTIONS` with `Access-Control-Allow-Origin: *` and
   `Access-Control-Allow-Headers: Content-Type, Authorization` (that is exactly what a browser preflight needs).

Change the API URL later? Change `VITE_API_BASE` in Vercel → **Redeploy** (Vite inlines env vars at build time, so
editing the variable alone does nothing).

### Front-end only: demo mode (this is what your Vercel link shows)

A static deploy has no backend, so the login screen alone would be a dead end. Instead the bundle ships a
**read-only demo**: `web/src/demo/fixtures.js` holds a captured snapshot of real API responses, and
`web/src/demo/mock.js` answers the same endpoints from it.

Visitors see **Open demo** on the login screen with three cards:

| Card | Opens as | Screens |
|---|---|---|
| Student | Aarav Mehta (21CSE001) | own profile, ranked matches, gap analysis, assessment questions, applications |
| Recruiter | HR — AyurTech AI Labs | company postings, explainable shortlist, hiring pipeline |
| Placement Officer | Placement Cell (TPO-9001) | cohort dashboard, branch analytics, every student, accounts + sign-in audit |

Once inside, a **`Demo data`** chip sits in the top bar, and anything that would write (apply, post an opening, move a
stage, submit an assessment, export a report) shows a toast: *"… needs the live Java API. This deployment hosts the UI
only — the demo is read-only."* Nothing pretends to save.

**On a deployment with no backend, signing in does not dead-end.** The app probes `/api/health` at start-up:

* if no API answers, the login card shows *"No Java API detected at this address…"*;
* typing a **demo account** (e.g. `aarav.mehta@student.skillbridge.edu` + `21CSE001`) opens that role's demo with a
  toast instead of an error — same as clicking the card;
* a wrong password for a demo email says what the demo password is; any other email explains that the deployment has
  no backend; **Register** says registration needs the live API.

This matters because a static host answers `POST /api/*` with **405** (Vercel) or **501** (`python -m http.server`),
which used to surface as a bare *"Request failed (405)"*. Both are now recognised as "no backend here".

Real login works whenever the API is reachable — the banner disappears, requests are genuine, and demo mode is opt-in
(`sessionStorage.skillbridge.demo`, cleared by "Sign out").

**Refreshing the snapshot** (only when the seed data or endpoints change):

```bash
java -cp "out:lib/*" com.skillbridge.web.ApiServer 8080     # terminal 1
cd web && npm i -D playwright && npx playwright install chromium
node tools/harvest-demo.mjs                                  # terminal 2, from the project root
npm run build
```

`tools/harvest-demo.mjs` signs in as each demo role, walks every screen (and every dropdown variant), and rewrites
`fixtures.js`. If you skip this, the demo simply shows the data as it was when the snapshot was taken.

Upgrade to the real thing: deploy the API (step 3A), add `VITE_API_BASE` in Vercel, **Redeploy**. Demo mode then stays
available as a fallback but normal sign-in works.

---

## 4. Verify the deployment (5 checks, 2 minutes)

```bash
BASE=https://your-service.onrender.com

curl -s $BASE/api/health          # {"ok":true,...,"auth":"MongoDB …","data":"MongoDB …"}
curl -s -o /dev/null -w "%{http_code}\n" $BASE/api/students          # 401  (no token)
curl -s -X POST $BASE/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"tpo@skillbridge.edu","password":"TPO-9001"}' | head -c 120   # token JSON
```

In the UI: login as officer → **Institution** → bottom panel shows accounts + `LOGIN OK` events (proving the
audit log went to Atlas). Then check Atlas → `skillbridge` → `users`, `students`, `opportunities`,
`applications`, `authlog`.

## 5. Honest caveats for the viva/demo

* **Free Render instances sleep** after ~15 min idle; the first hit takes ~30–60 s. Open the link once before your demo.
* **Ephemeral disk**: `data/*.txt` is a seed only. Atlas is the real store — that's exactly why the mirror exists.
* **Public demo = public data.** Roll-number passwords are weak by design (see `docs/auth-guide.md` §9).
  Point it at the demo dataset, never at real student records, and drop `tpo@skillbridge.edu` / `TPO-9001` from
  any link you share widely.
* **Two Mongo stores, one truth**: local mode uses `mongodb://localhost:27017`; cloud mode uses the Atlas URI.
  Same code, same collections.
* **Don't** turn on `SKILLBRIDGE_BLOCK_FREE_EMAIL=false` on a public deploy "just to make signup easier" —
  that's the only registration gate you have.

## 6. Troubleshooting

| Symptom | Cause / fix |
|---|---|
| Render build fails at `javac` | `lib/*.jar` didn't get pushed (check `.gitignore`, then `git add -f lib`) |
| Render crashes: `IllegalStateException: MongoDB required but unreachable` | Atlas URI wrong, or the IP allowlist isn't `0.0.0.0/0` |
| `MongoTimeoutException` at boot | Atlas cluster paused (free tiers idle out) → resume in Atlas UI, redeploy |
| Render: *no open ports detected* | The service didn't pass `${PORT}` — build from the repo's `Dockerfile`, don't override the start command |
| Vercel build OK but login says *Failed to fetch* | `VITE_API_BASE` missing/wrong, or you didn't redeploy after adding it |
| Vercel: CORS error in console | You're pointing at an **old** API build (pre-`Authorization` CORS fix) → redeploy Render |
| Vercel 404 on refresh | `web/vercel.json` rewrite missing — set Root Directory to `web` |
| Login works locally but not in cloud | Different Mongo: local seeds demo accounts locally; cloud seeds them into Atlas on first empty boot |
| Want to reset the cloud data | Atlas → `skillbridge` → drop `users`/`students`/… then restart the Render service |
