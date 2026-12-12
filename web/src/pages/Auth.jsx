import { useState } from 'react'
import Icon from '../components/Icons.jsx'
import { apiPost } from '../api'
import { DEMO_ACCOUNTS, demoAccountFor, demoRoleForCredentials } from '../demo/mock.js'

const ROLE_TABS = [
  { code: 'STUDENT', label: 'Student', hint: 'Roll number is your password' },
  { code: 'RECRUITER', label: 'Recruiter', hint: 'Staff ID is your password' },
  { code: 'OFFICER', label: 'Placement cell', hint: 'Staff ID is your password' }
]

const DEMO = [
  { role: 'Student', email: 'aarav.mehta@student.skillbridge.edu', password: '21CSE001' },
  { role: 'Recruiter', email: 'hr@ayurtech.example', password: 'AYUR-301' },
  { role: 'Placement Officer', email: 'tpo@skillbridge.edu', password: 'TPO-9001' }
]

const BRANCHES = ['CSE', 'IT', 'AIML', 'ECE', 'MECH', 'CIVIL']

const DEMO_ROLES = [
  { code: 'STUDENT', icon: 'user' },
  { code: 'RECRUITER', icon: 'briefcase' },
  { code: 'OFFICER', icon: 'chart' }
]

export default function Auth({ onAuthed, notice, onDemo, apiDown = false }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({
    email: '',
    password: '',
    name: '',
    rollNo: '',
    role: 'STUDENT',
    organization: '',
    branch: 'CSE',
    cgpa: 7.5
  })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const set = (patch) => setForm((current) => ({ ...current, ...patch }))

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const payload =
        mode === 'login'
          ? { email: form.email, password: form.password }
          : {
              name: form.name,
              email: form.email,
              rollNo: form.rollNo,
              role: form.role,
              organization: form.organization,
              branch: form.branch,
              cgpa: Number(form.cgpa)
            }
      const session = await apiPost(`/api/auth/${mode}`, payload)
      onAuthed(session)
    } catch (apiError) {
      // Static hosting (Vercel) has no Java API. Rather than dead-ending the
      // visitor, accept the demo credentials and open the snapshot instead.
      if (apiError.offline && mode === 'login') {
        const roleCode = demoRoleForCredentials(form.email, form.password)
        if (roleCode) {
          setError('')
          onDemo?.(roleCode, 'No Java API at this address — opened the demo snapshot with that account.')
          return
        }
        const known = demoAccountFor(form.email)
        setError(
          known
            ? `This deployment has no backend, so passwords are not checked. The demo password for ` +
              `${known.email} is ${known.rollNo} — or click "Open demo".`
            : apiError.message
        )
        return
      }
      setError(
        apiError.offline && mode === 'register'
          ? 'Registration needs the live Java API. This deployment hosts the UI only — use "Open demo".'
          : apiError.message
      )
    } finally {
      setBusy(false)
    }
  }

  const fill = (demo) => {
    setMode('login')
    setError('')
    set({ email: demo.email, password: demo.password })
  }

  return (
    <div className="auth-shell">
      <aside className="auth-aside">
        <div className="brand">
          <span className="brand-mark">
            <Icon name="bolt" size={20} />
          </span>
          <div>
            <div className="brand-name">SkillBridge</div>
            <div className="brand-sub">SIH26044 · Portal</div>
          </div>
        </div>

        <div>
          <h1 className="auth-title">One skill-exchange layer for students, industry and the institution.</h1>
          <p className="subtle" style={{ marginTop: 10, maxWidth: 460 }}>
            Sign in to see your explainable match score, take a skill assessment, publish an opening, or read the
            placement cell's readiness analytics — each role sees only what it should.
          </p>
        </div>

        <ul className="auth-list">
          <li><Icon name="check" size={15} /> Weighted, explainable skill matching</li>
          <li><Icon name="check" size={15} /> Roll number as password — hashed with PBKDF2, never stored in plain text</li>
          <li><Icon name="check" size={15} /> Bearer-token sessions, 12-hour expiry</li>
          <li><Icon name="check" size={15} /> MongoDB user store with an automatic file fallback</li>
        </ul>

        <div className="auth-demo">
          <div className="auth-demo-head">
            <span className="chip good"><Icon name="play" size={12} /> Open demo</span>
            <span className="faint" style={{ fontSize: 11.5 }}>
              no sign-in needed — explore the portal with real snapshot data
            </span>
          </div>
          <div className="auth-demo-grid">
            {DEMO_ROLES.map((item) => {
              const account = DEMO_ACCOUNTS[item.code]
              return (
                <button
                  key={item.code}
                  type="button"
                  className="auth-demo-card"
                  onClick={() => onDemo?.(item.code)}
                >
                  <Icon name={item.icon} size={15} />
                  <span className="auth-demo-card-role">{account.role}</span>
                  <span className="faint" style={{ fontSize: 11 }}>{account.blurb}</span>
                </button>
              )
            })}
          </div>
          <div className="faint" style={{ fontSize: 11, marginTop: 8 }}>
            Read-only: the demo answers from a captured snapshot of the Java API, so sign-in, applying or
            posting needs the live API running.
          </div>
        </div>

        <div className="auth-demo-row-wrap">
          <div className="section-title" style={{ marginBottom: 8 }}>Demo accounts — click to fill</div>
          <div className="stack-8">
            {DEMO.map((demo) => (
              <button key={demo.email} className="auth-demo-row" onClick={() => fill(demo)} type="button">
                <span className="chip accent">{demo.role}</span>
                <span className="grow truncate" style={{ textAlign: 'left' }}>
                  {demo.email}
                  <span className="faint"> / {demo.password}</span>
                </span>
                <Icon name="arrowRight" size={14} />
              </button>
            ))}
          </div>
        </div>
      </aside>

      <main className="auth-main">
        <form className="card auth-card" onSubmit={submit}>
          {apiDown && (
            <div className="auth-alert info" style={{ marginBottom: 14 }}>
              <Icon name="info" size={15} />
              <span>
                No Java API detected at this address — this deployment serves the UI only. Sign in with a demo
                account and you'll land in the read-only demo, or use <strong>Open demo</strong>.
              </span>
            </div>
          )}
          <div className="seg" style={{ width: '100%', marginBottom: 18 }}>
            <button
              type="button"
              className={mode === 'login' ? 'active' : ''}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('login')
                setError('')
              }}
            >
              Sign in
            </button>
            <button
              type="button"
              className={mode === 'register' ? 'active' : ''}
              style={{ flex: 1 }}
              onClick={() => {
                setMode('register')
                setError('')
              }}
            >
              Register
            </button>
          </div>

          <h2 style={{ fontSize: 19, marginBottom: 4 }}>
            {mode === 'login' ? 'Welcome back' : 'Create your account'}
          </h2>
          <p className="subtle" style={{ fontSize: 12.5, marginBottom: 18 }}>
            {mode === 'login'
              ? 'Use your registered email and your roll number / staff ID as the password.'
              : 'Your password is your roll number (students) or staff ID (recruiters & placement cell).'}
          </p>

          {notice ? (
            <div className="auth-alert info">
              <Icon name="info" size={15} /> {notice}
            </div>
          ) : null}
          {error ? (
            <div className="auth-alert err">
              <Icon name="alert" size={15} /> {error}
            </div>
          ) : null}

          {mode === 'register' && (
            <>
              <div className="field" style={{ marginBottom: 12 }}>
                <label>Full name</label>
                <input
                  className="input"
                  value={form.name}
                  onChange={(event) => set({ name: event.target.value })}
                  placeholder="Rahul Verma"
                  required
                />
              </div>

              <div className="field" style={{ marginBottom: 12 }}>
                <label>I am a…</label>
                <div className="row wrap gap-sm">
                  {ROLE_TABS.map((tab) => (
                    <button
                      key={tab.code}
                      type="button"
                      className={`btn btn-sm ${form.role === tab.code ? 'btn-primary' : ''}`}
                      onClick={() => set({ role: tab.code })}
                    >
                      {tab.label}
                    </button>
                  ))}
                </div>
                <span className="faint" style={{ fontSize: 11 }}>
                  {ROLE_TABS.find((tab) => tab.code === form.role)?.hint}
                </span>
              </div>

              {form.role === 'RECRUITER' && (
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Company name</label>
                  <input
                    className="input"
                    value={form.organization}
                    onChange={(event) => set({ organization: event.target.value })}
                    placeholder="AyurTech AI Labs"
                    required
                  />
                </div>
              )}

              {form.role === 'STUDENT' && (
                <div className="grid g-2" style={{ marginBottom: 12 }}>
                  <div className="field">
                    <label>Branch</label>
                    <select className="select" value={form.branch} onChange={(event) => set({ branch: event.target.value })}>
                      {BRANCHES.map((branch) => (
                        <option key={branch} value={branch}>{branch}</option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>CGPA</label>
                    <input
                      className="input"
                      type="number"
                      step="0.1"
                      min="0"
                      max="10"
                      value={form.cgpa}
                      onChange={(event) => set({ cgpa: event.target.value })}
                    />
                  </div>
                </div>
              )}
            </>
          )}

          <div className="field" style={{ marginBottom: 12 }}>
            <label>Email</label>
            <input
              className="input"
              type="email"
              value={form.email}
              onChange={(event) => set({ email: event.target.value })}
              placeholder="you@college.edu"
              autoComplete="username"
              required
            />
          </div>

          {mode === 'login' ? (
            <div className="field" style={{ marginBottom: 18 }}>
              <label>Password (your roll number / staff ID)</label>
              <input
                className="input"
                type="password"
                value={form.password}
                onChange={(event) => set({ password: event.target.value })}
                placeholder="21CSE001"
                autoComplete="current-password"
                required
              />
            </div>
          ) : (
            <div className="field" style={{ marginBottom: 18 }}>
              <label>Roll number / staff ID (this becomes your password)</label>
              <input
                className="input"
                value={form.rollNo}
                onChange={(event) => set({ rollNo: event.target.value })}
                placeholder="21CSE099"
                required
              />
              {form.role === 'STUDENT' && (
                <span className="faint" style={{ fontSize: 11 }}>
                  New roll numbers get a fresh student profile that you can calibrate with the assessment.
                </span>
              )}
            </div>
          )}

          <button className="btn btn-primary" style={{ width: '100%' }} disabled={busy} type="submit">
            {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
            <Icon name="arrowRight" size={16} />
          </button>

          <p className="faint" style={{ fontSize: 11, marginTop: 14, lineHeight: 1.6 }}>
            Passwords are stored as PBKDF2-HMAC-SHA256 hashes (120 000 iterations, per-user salt). This is a
            hackathon prototype — for production you would add email verification and a real password policy.
          </p>
        </form>
      </main>
    </div>
  )
}
