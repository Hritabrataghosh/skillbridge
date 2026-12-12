# Login, registration and MongoDB — setup & run guide

SkillBridge now has **real authentication with three roles**, enforced by the Java API (not just hidden in the UI).

| Role | Password | Can do |
|---|---|---|
| **Student** | their roll number | see/edit **only their own** profile, take the assessment, apply, track applications |
| **Recruiter** | their staff ID | post openings **for their own company only**, see that company's shortlists, move the pipeline |
| **Placement Officer** | their staff ID | cohort analytics, every student profile, CSV/HTML exports |

Anything else returns **`403 Forbidden`**; no token returns **`401 Unauthorized`**.

```
Login screen (React)  ──POST /api/auth/login──►  AuthService
     ▲                                            │  PBKDF2 verify
     │  { token, role, rollNo }                   ▼
     └──────────  Bearer sb_…  ──────────►     UserStore  ──►  MongoDB  skillbridge.users
                                                   └───►  data/users.txt   (fallback)
```

---

## 1. One-time: get the driver jars (already in `lib/`)

The project ships the official MongoDB Java driver, so **nothing to download** if you unzipped the latest `skillbridge.zip`:

```
lib/bson-5.2.1.jar
lib/mongodb-driver-core-5.2.1.jar
lib/mongodb-driver-sync-5.2.1.jar
```

If those files are missing (older copy), fetch them once:

```bash
mkdir -p lib && cd lib
curl -LO https://repo1.maven.org/maven2/org/mongodb/bson/5.2.1/bson-5.2.1.jar
curl -LO https://repo1.maven.org/maven2/org/mongodb/mongodb-driver-core/5.2.1/mongodb-driver-core-5.2.1.jar
curl -LO https://repo1.maven.org/maven2/org/mongodb/mongodb-driver-sync/5.2.1/mongodb-driver-sync-5.2.1.jar
cd ..
```

> Any MongoDB driver 4.x/5.x works — just keep the three jars consistent.

## 2. One-time: make sure MongoDB is running

```bash
mongod --version            # is it installed?
mongosh                     # can you connect? (Ctrl+D to exit)
```

* **Windows:** run *MongoDB Server* as a service (`services.msc` → MongoDB → Start), or `mongod --dbpath C:\data\db`.
* **macOS (Homebrew):** `brew services start mongodb-community`
* **Linux:** `sudo systemctl start mongod`

You do **not** need to create the database or collection — the app creates `skillbridge.users` and a **unique index on `email`** on first connect:

```bash
mongosh skillbridge --eval "db.users.find({}, {email:1, role:1, rollNo:1, _id:0}).pretty()"
```

That is how you show the examiners that accounts really are in MongoDB.

Optional settings (environment variables):

| Variable | Default | Meaning |
|---|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017` | Atlas / custom port / auth-enabled URI |
| `SKILLBRIDGE_USER_STORE` | `auto` | `auto` = try Mongo then fall back to a file; `mongo` = fail if unavailable; `file` = always use `data/users.txt` |
| `SKILLBRIDGE_DATA_STORE` | `auto` | Same idea for students / opportunities / applications (`data/*.txt` ↔ Mongo mirror) |
| `SKILLBRIDGE_AUDIT_STORE` | inherits | `file` writes the audit trail to `data/auth.log` instead of `skillbridge.authlog` |
| `SKILLBRIDGE_BLOCK_FREE_EMAIL` | `true` | `false` lets a student register with gmail/yahoo/outlook |
| `SKILLBRIDGE_EMAIL_DOMAINS` | *(unset)* | Comma list such as `jnec.ac.in,iitkgp.ac.in` — when set, only those domains are accepted |

PowerShell: `$env:MONGODB_URI="mongodb+srv://user:pass@cluster.mongodb.net"` · bash: `export MONGODB_URI=...`

## 3. Build (2 commands, once)

```bash
# macOS / Linux
find src -name "*.java" > sources.txt
javac -cp "lib/*" -d out @sources.txt
```

```powershell
# Windows PowerShell  — note the double quotes around lib/*
Get-ChildItem -Recurse -Filter *.java src | Select-Object -ExpandProperty FullName | Set-Content sources.txt
javac -cp "lib/*" -d out "@sources.txt"
```

```bash
cd web && npm install && npm run build && cd ..
```

> The `-cp "lib/*"` on **javac** is what lets the code see the Mongo driver. On Windows the runtime separator is `;` instead of `:`.

## 4. Run

```bash
# macOS / Linux
./run.sh          # compiles, then starts the console app (if you want the CLI)
./run-web.sh      # starts the REST API + web UI on :8080

# Windows
run.bat
run-web.bat
```

Manual equivalent (what you will demo):

```bash
java -cp "out:lib/*" com.skillbridge.web.ApiServer 8080      # macOS/Linux
java -cp "out;lib/*" com.skillbridge.web.ApiServer 8080      # Windows
```

Startup banner tells you which store is active:

```
  user store      : MongoDB at mongodb://localhost:27017
  Demo logins created   (email  /  password)
    aarav.mehta@student.skillbridge.edu  /  21CSE001   (Student)
    ...
  auth            : MongoDB (skillbridge.users)
```

If MongoDB is **not** running you will see:

```
  user store      : MongoDB unavailable (MongoTimeoutException at mongodb://localhost:27017)
                    falling back to data/users.txt
```

…and everything still works — that fallback is deliberate, so a lab machine without a database can still demo login.

## 5. Demo credentials (auto-created on an empty store)

| Role | Email | Password |
|---|---|---|
| Student | `aarav.mehta@student.skillbridge.edu` | `21CSE001` |
| Student | `diya.sharma@student.skillbridge.edu` | `21CSE002` |
| Recruiter (AyurTech AI Labs) | `hr@ayurtech.example` | `AYUR-301` |
| Placement Officer | `tpo@skillbridge.edu` | `TPO-9001` |

The login screen lists these as **“click to fill”** chips — one click and you are in.

## 6. Registering a new user

1. Open <http://localhost:8080> → **Register** tab.
2. Fill name, pick **I am a…** (Student / Recruiter / Placement cell), then email and roll number / staff ID.
   * Students also pick **branch** + **CGPA**.
   * Recruiters must enter their **company name** — it locks their postings to that company.
3. The **roll number becomes the password** (hashed with PBKDF2-HMAC-SHA256, 120 000 iterations, per-user salt — the plain value is never stored).
4. You are logged in immediately. A student registration **creates their student profile** (0 skills), so they land straight on the portal and can calibrate it with the assessment.

Verify in MongoDB:

```bash
mongosh skillbridge --eval "db.users.find({}, {email:1, role:1, passwordHash:1, salt:1, _id:0}).limit(2).pretty()"
```

You will see `passwordHash` (base64) and `salt` — never the roll number.

## 6b. Email rules (why `abc@gmail.com` is refused)

Self-registration means anyone can create an account — so the *email* is the only identity signal you have. The API
therefore enforces a policy **before** it creates anything (`AuthService.checkEmailPolicy`):

| Attempt | Result |
|---|---|
| `abc@gmail.com` as a **student** | `400 @gmail.com is a personal inbox. Register with your college email …` |
| `abc@gmail.com` as a **placement officer** | refused, same rule |
| `abc@gmail.com` as a **recruiter** | allowed (many small firms register with the owner's mailbox) |
| `abc@def` (no TLD) · `a..b@x.com` · `@x.com` | `400 'abc@def' is not a valid email address …` |
| `neha@student.skillbridge.edu` | accepted, profile created |
| duplicate email | `400 An account with this email already exists - sign in instead.` |
| duplicate roll number for the same role | `400 This roll number is already registered for a student account.` |
| empty name / roll < 3 chars | `400 Full name is required` / `Roll number must be 3-24 characters …` |

Blocked domains: gmail, googlemail, yahoo(.com/.in/.co.in), ymail, outlook(.com/.in), hotmail(.com/.co.uk), live,
msn, rediffmail, rediff, icloud, me.com, aol, protonmail, proton.me, gmx, mail.com, mail.ru, yandex.

Want it stricter? Point it at your own college:

```powershell
$env:SKILLBRIDGE_EMAIL_DOMAINS="jnec.ac.in,student.skillbridge.edu"   # only these two are accepted
java -cp "out;lib/*" com.skillbridge.web.ApiServer 8080
```

Best-effort plus a note for the viva: the real check is still at **login** — an unknown email or a wrong roll number is
rejected with `400`, and every attempt is written to the audit trail (§6c).

## 6c. Users, sign-ins and sign-outs — the audit trail

Every registration, sign-in, failed sign-in and sign-out is recorded, so it is not just "the UI says so":

| Event | When |
|---|---|
| `REGISTER` / `REGISTER_FAILED` | account created, or the reason it was refused |
| `LOGIN_OK` | successful sign-in (email, role, IP) |
| `LOGIN_FAILED` | unknown email, wrong password, missing field |
| `LOGOUT` | token destroyed |

Stored in **MongoDB → `skillbridge.authlog`** (fallback `data/auth.log`):

```
# Compass: skillbridge → authlog → Documents
{ event: "LOGIN_OK",     email: "tpo@skillbridge.edu", role: "OFFICER", detail: "signed in",
  ip: "127.0.0.1", userAgent: "Mozilla/5.0 …", at: "2026-12-12T08:06:38.104Z" }
{ event: "LOGIN_FAILED", email: "rohan.das@student.skillbridge.edu", role: "STUDENT",
  detail: "wrong password", ip: "127.0.0.1", at: "2026-12-12T08:07:12.883Z" }
```

Queries worth showing:

```javascript
db.authlog.find({ event: "LOGIN_FAILED" }).sort({ _id: -1 }).limit(10)   // brute-force attempts
db.authlog.aggregate([{ $group: { _id: "$email", n: { $sum: 1 } } }, { $sort: { n: -1 } }])
db.users.find({}, { email: 1, role: 1, lastLoginAt: 1, _id: 0 })         // who exists, when last in
```

…and in the product: sign in as the placement officer → **Institution** → *Accounts & sign-in activity*
(see `docs/screenshots/08-accounts-activity.png`). Two tables, both live: every account with its role + last sign-in,
and the event stream. HTTP equivalents (officer only):

```bash
curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/auth/users
curl -H "Authorization: Bearer $TOKEN" "localhost:8080/api/auth/activity?limit=50"
```

## 6d. Where the students / postings / applications live

Those three used to be text files only. Now they are mirrored into MongoDB, so Compass shows the whole app:

| Collection | One document per | Main fields |
|---|---|---|
| `skillbridge.students` | student | `_id`/`rollNo`, `name`, `branch`, `cgpa`, `graduationYear`, `skills: { Java: 70, … }`, `certifications: []` |
| `skillbridge.opportunities` | posting | `_id`/`id` (`OPP-001`), `type`, `organization`, `title`, `location`, `stipendPerMonth`, `open`, `requirements: [{ skill, level, weight }]` |
| `skillbridge.applications` | application | `_id`/`id`, `rollNo`, `opportunityId`, `matchScore`, `status`, `appliedOn` |
| `skillbridge.users` | login | `email` (unique index), `passwordHash`, `salt`, `role`, `rollNo`, `organization`, `lastLoginAt` |
| `skillbridge.authlog` | audit event | `event`, `email`, `role`, `detail`, `ip`, `userAgent`, `at` |

How the sync behaves (this is the part that answers "is it really in the database?"):

1. **First run** — `data/*.txt` is read, then pushed to Mongo (`(demo dataset seeded)` in the banner).
2. **Every later run** — Mongo wins: the banner prints `(data loaded from the database mirror)`. Delete Compass
   documents and they are gone from the app too.
3. **Every write** — applying to a drive, a recruiter posting a job, a stage change, a new registration: the files are
   rewritten **and** the three collections are replaced, so both copies always agree.
4. **No Mongo running** — the mirror is skipped silently (`data mirror : flat files only`), console app unaffected.

Queries to demo in Compass:

```javascript
db.students.find({ "skills.Java": { $gte: 70 } })                  // who is strong in Java
db.students.find({}, { name: 1, cgpa: 1 }).sort({ cgpa: -1 })      // CGPA leaderboard
db.opportunities.find({ organization: "AyurTech AI Labs" })
db.applications.find({ status: "INTERVIEW" })
db.students.aggregate([{ $group: { _id: "$branch", n: { $sum: 1 } } }])
```

## 7. Verify it yourself (each line should behave as stated)

```bash
# 1. login
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"aarav.mehta@student.skillbridge.edu","password":"21CSE001"}' \
  | python3 -c "import sys,json;print(json.load(sys.stdin)['token'])")

# 2. no token → 401
curl -s -o /dev/null -w "%{http_code}\n" localhost:8080/api/students

# 3. student token → 403 on the cohort list, 200 on own profile, 403 on someone else's
curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $TOKEN" localhost:8080/api/students
curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $TOKEN" localhost:8080/api/students/21CSE001
curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $TOKEN" localhost:8080/api/students/21CSE002

# 4. student token → 403 on analytics (officer only)
curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer $TOKEN" localhost:8080/api/analytics/overview

# 5. who am I?
curl -s -H "Authorization: Bearer $TOKEN" localhost:8080/api/auth/me
```

In the browser, the same thing is visible: a student only gets **Student portal** and **Skill assessment** in the sidebar; a recruiter only **Industry** (with their company locked); an officer gets **Overview**, **Institution** and **Students**.

## 8. Troubleshooting

| Symptom | Cause / fix |
|---|---|
| `ClassNotFoundException: com.mongodb.client.MongoClient` | You compiled/ran without `-cp "lib/*"` (or `"lib/*"` without quotes in PowerShell) |
| `MongoTimeoutException` in the banner | MongoDB not running — start it, or ignore it (file fallback is active) |
| `WARNING: SLF4J not found on the classpath` | Harmless driver notice (we deliberately ship no logging framework) — it does not affect anything |
| `401 Sign in required` on every call | Token missing/expired (12 h) or the API was restarted — sign in again |
| `403 Your role (Student) cannot access this resource` | Working as designed: use an officer account for analytics |
| `Incorrect password. Your password is your roll number` | Password = the roll number **you registered with**, uppercased |
| `An account with this email already exists` | Sign in instead, or use a different email / delete the doc in `mongosh` |
| Port 8080 busy | `java -cp "out:lib/*" com.skillbridge.web.ApiServer 8090` |
| `data mirror : flat files only` in the banner | Mongo not reachable **or** `SKILLBRIDGE_DATA_STORE=file` — students/postings then live only in `data/*.txt` |
| Compass shows `students` but the app shows 12 while Mongo has more | You edited Mongo by hand; the app only reads at start-up. Restart it |
| `@gmail.com is a personal inbox` | Working as designed (§6b) — use a college email, or set `SKILLBRIDGE_BLOCK_FREE_EMAIL=false` |
| Want a clean slate | Stop the server, then `mongosh skillbridge --eval "db.dropDatabase()"` **and** delete `data/*.txt`; restart → the demo dataset and the 4 demo logins are re-created in both places |

## 9. Honest security notes (say these before the jury asks)

* Roll-number-as-password is **weak by construction** (guessable if the roster is public). The mitigation here is hashing + role scoping; for production you would force a real password at first login, add email OTP/verification, lockouts and rate limiting.
* Sessions are **in-memory bearer tokens** with a 12-hour TTL: restarting the API logs everyone out (safe default, no Redis needed).
* All authorisation happens **server-side** in `ApiServer` (`deny`, `ownsStudent`, company scoping) — hiding nav items in React is cosmetic, never the actual control.
* Next upgrades if you want them: refresh tokens, HTTPS, MongoDB field-level encryption for PII, audit log of every shortlist/stage change.
