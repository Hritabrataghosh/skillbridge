import { useCallback, useEffect, useMemo, useState } from 'react'
import Icon from './components/Icons.jsx'
import { Toasts } from './components/Ui.jsx'
import { apiGet, apiPost, initials, loadToken, setToken } from './api'
import { demoRole, isDemo, startDemo, stopDemo } from './demo/mock.js'
import Auth from './pages/Auth.jsx'
import Dashboard from './pages/Dashboard.jsx'
import Student from './pages/Student.jsx'
import Assessment from './pages/Assessment.jsx'
import Recruiter from './pages/Recruiter.jsx'
import Officer from './pages/Officer.jsx'

const ROUTES = {
  dashboard: {
    label: 'Overview',
    icon: 'dashboard',
    title: 'Placement command centre',
    sub: 'Cohort readiness, skill demand and the hiring funnel in one view'
  },
  student: {
    label: 'Student portal',
    icon: 'user',
    title: 'Student portal',
    sub: 'Skill profile, ranked matches, explainable gap analysis and applications'
  },
  assessment: {
    label: 'Skill assessment',
    icon: 'quiz',
    title: 'Skill assessment',
    sub: 'Three role-aligned question sets that write straight into the skill profile'
  },
  recruiter: {
    label: 'Industry',
    icon: 'briefcase',
    title: 'Industry portal',
    sub: 'Post openings, see explainable shortlists and run the hiring pipeline'
  },
  officer: {
    label: 'Institution',
    icon: 'chart',
    title: 'Placement officer dashboard',
    sub: 'Branch readiness, skill-shortage heatmap, funnel and exportable reports'
  }
}

const NAV_BY_ROLE = {
  STUDENT: ['student', 'assessment'],
  RECRUITER: ['recruiter'],
  OFFICER: ['dashboard', 'officer', 'student']
}

export default function App() {
  const [session, setSession] = useState(null)
  const [booting, setBooting] = useState(true)
  const [notice, setNotice] = useState('')
  const [route, setRoute] = useState('student')
  const [students, setStudents] = useState([])
  const [opportunities, setOpportunities] = useState([])
  const [pickRoll, setPickRoll] = useState('')
  const [toasts, setToasts] = useState([])
  const [apiDown, setApiDown] = useState(false)

  const toast = useCallback((message, type = 'info') => {
    const id = Date.now() + Math.random()
    setToasts((current) => [...current, { id, message, type }])
    setTimeout(() => setToasts((current) => current.filter((item) => item.id !== id)), 4200)
  }, [])

  const dismiss = useCallback((id) => {
    setToasts((current) => current.filter((item) => item.id !== id))
  }, [])

  const signOut = useCallback(async (message = '') => {
    try {
      await apiPost('/api/auth/logout', {})
    } catch (error) {
      /* token may already be gone - nothing to do */
    }
    setToken('')
    if (isDemo()) stopDemo()
    setSession(null)
    setStudents([])
    setOpportunities([])
    setPickRoll('')
    setNotice(message)
  }, [])

  const onAuthed = useCallback((data, registered = false) => {
    setToken(data.token)
    setSession(data)
    setNotice('')
    setRoute(NAV_BY_ROLE[data.roleCode]?.[0] || 'student')
    if (registered) {
      toast(
        data.createdStudentProfile
          ? `Account created. A student profile for ${data.rollNo} is ready — take the assessment to calibrate it.`
          : `Welcome, ${data.name}!`,
        'ok'
      )
    }
  }, [toast])

  /* is there a Java API behind this deployment at all? */
  useEffect(() => {
    if (isDemo()) return
    apiGet('/api/health')
      .then(() => setApiDown(false))
      .catch(() => setApiDown(true))
  }, [])

  /* demo mode: no token, no API - open the selected role straight away */
  useEffect(() => {
    if (!isDemo()) return
    const demoState = startDemo(demoRole())
    setSession(demoState)
    setRoute(NAV_BY_ROLE[demoState.roleCode]?.[0] || 'student')
    setBooting(false)
  }, [])

  /* restore a previous session on reload */
  useEffect(() => {
    const existing = loadToken()
    if (!existing) {
      setBooting(false)
      return
    }
    apiGet('/api/auth/me')
      .then((me) => {
        setSession(me)
        setRoute(NAV_BY_ROLE[me.roleCode]?.[0] || 'student')
      })
      .catch(() => setToken(''))
      .finally(() => setBooting(false))
  }, [])

  /* role-scoped context: officer sees the cohort, a student sees only themselves */
  const loadContext = useCallback(async () => {
    if (!session) return
    try {
      if (session.roleCode === 'OFFICER') {
        const data = await apiGet('/api/students')
        setStudents(data.students || [])
        setOpportunities(data.opportunities || [])
        setPickRoll((current) => current || data.students?.[0]?.roll || '')
      } else if (session.roleCode === 'STUDENT') {
        const [profile, postings] = await Promise.all([
          apiGet(`/api/students/${session.rollNo}`),
          apiGet('/api/opportunities')
        ])
        setStudents([profile])
        setOpportunities(postings.opportunities || [])
        setPickRoll(session.rollNo)
      } else {
        const postings = await apiGet('/api/opportunities')
        setOpportunities(postings.opportunities || [])
        setStudents([])
      }
    } catch (error) {
      if (error.status === 401) {
        signOut('Your session expired. Please sign in again.')
      } else {
        toast(error.message, 'err')
      }
    }
  }, [session, signOut, toast])

  useEffect(() => {
    loadContext()
  }, [loadContext])

  const enterDemo = useCallback((roleCode, message = '') => {
    const demoState = startDemo(roleCode)
    setSession(demoState)
    setRoute(NAV_BY_ROLE[demoState.roleCode]?.[0] || 'student')
    setNotice('')
    toast(message || `Demo mode as ${demoState.role} — snapshot data, read-only.`, 'ok')
  }, [toast])

  const nav = useMemo(
    () => (session ? (NAV_BY_ROLE[session.roleCode] || []).map((id) => ({ id, ...ROUTES[id] })) : []),
    [session]
  )

  const active = ROUTES[route] || ROUTES.student
  const activeRoll = session?.roleCode === 'STUDENT' ? session.rollNo : pickRoll

  const applicationCount =
    session?.roleCode === 'STUDENT'
      ? students[0]?.applicationCount || 0
      : session?.roleCode === 'RECRUITER'
        ? opportunities.reduce((sum, item) => sum + (item.applications || 0), 0)
        : students.reduce((sum, item) => sum + (item.applicationCount || 0), 0)

  if (booting) {
    return (
      <div className="boot">
        <div className="row gap-sm">
          <span className="spin" style={{ display: 'inline-flex' }}>
            <Icon name="refresh" size={16} />
          </span>
          Starting SkillBridge…
        </div>
      </div>
    )
  }

  if (!session) {
    return (
      <>
        <Auth onAuthed={onAuthed} notice={notice} onDemo={enterDemo} apiDown={apiDown} />
        <Toasts items={toasts} onDismiss={dismiss} />
      </>
    )
  }

  return (
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">
            <Icon name="bolt" size={20} />
          </span>
          <div>
            <div className="brand-name">SkillBridge</div>
            <div className="brand-sub">SIH26044 · Portal</div>
          </div>
        </div>

        <div className="card tight" style={{ background: 'rgba(79,140,255,0.08)', borderColor: 'rgba(79,140,255,0.24)' }}>
          <div className="row gap-sm">
            <span className="avatar" style={{ width: 34, height: 34, flex: '0 0 34px', borderRadius: 10, fontSize: 12 }}>
              {initials(session.name)}
            </span>
            <div className="grow" style={{ minWidth: 0 }}>
              <div className="truncate" style={{ fontSize: 12.5, fontWeight: 650 }}>{session.name}</div>
              <div className="faint truncate" style={{ fontSize: 10.5 }}>{session.email}</div>
            </div>
          </div>
          <div className="row gap-sm" style={{ marginTop: 9 }}>
            <span className="chip accent">{session.role}</span>
            {session.organization ? <span className="chip plain truncate">{session.organization}</span> : null}
          </div>
        </div>

        <nav className="nav">
          <div className="nav-label">Your workspace</div>
          {nav.map((item) => (
            <button
              key={item.id}
              className={`nav-item ${route === item.id ? 'active' : ''}`}
              onClick={() => setRoute(item.id)}
            >
              <Icon name={item.icon} size={18} />
              {item.label}
            </button>
          ))}
        </nav>

        <div className="nav-spacer" />

        <div className="card tight">
          <div className="row gap-sm" style={{ marginBottom: 6 }}>
            <Icon name="users" size={15} />
            <strong style={{ fontSize: 12.5 }}>
              {session.roleCode === 'STUDENT'
                ? 'Your profile'
                : session.roleCode === 'RECRUITER'
                  ? `${new Set(opportunities.map((item) => item.id)).size} postings`
                  : `${students.length} students`}
            </strong>
          </div>
          <div className="subtle" style={{ fontSize: 11.5 }}>
            {session.roleCode === 'STUDENT'
              ? `${Math.round(students[0]?.avgSkill || 0)}/100 average skill · ${applicationCount} applications`
              : session.roleCode === 'RECRUITER'
                ? `${applicationCount} applications received`
                : `${opportunities.length} postings · ${applicationCount} applications`}
          </div>
        </div>

        <button className="btn btn-sm btn-ghost" style={{ width: '100%' }} onClick={() => signOut('')}>
          <Icon name="logout" size={15} /> Sign out
        </button>

        <div className="nav-foot">
          Java 21 REST API + React 18<br />
          Bearer tokens · PBKDF2 hashes<br />
          Smart India Hackathon 2026
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div>
            <h1>{active.title}</h1>
            <div className="sub">{active.sub}</div>
          </div>

          <div className="topbar-right">
            {isDemo() && (
              <span className="chip good" title="Read-only snapshot of the Java API - no backend needed">
                <Icon name="play" size={12} /> Demo data
              </span>
            )}
            <span className="pill-live">
              <span className="dot" /> {session.role} session
            </span>

            {session.roleCode === 'OFFICER' && route === 'student' && students.length > 0 && (
              <label className="row" style={{ gap: 8 }}>
                <span className="subtle" style={{ fontSize: 11.5 }}>Viewing</span>
                <select className="select" style={{ width: 250 }} value={pickRoll} onChange={(event) => setPickRoll(event.target.value)}>
                  {students.map((student) => (
                    <option key={student.roll} value={student.roll}>
                      {student.name} · {student.roll} · {student.branch}
                    </option>
                  ))}
                </select>
              </label>
            )}

            <button className="btn btn-ghost btn-sm" onClick={loadContext} title="Reload from the Java API">
              <Icon name="refresh" size={15} /> Refresh
            </button>
          </div>
        </header>

        <div className="content">
          {route === 'dashboard' ? (
            <Dashboard students={students} opportunities={opportunities} toast={toast} go={setRoute} />
          ) : route === 'student' ? (
            <Student
              roll={activeRoll}
              students={students}
              toast={toast}
              go={setRoute}
              refreshStudents={loadContext}
            />
          ) : route === 'assessment' ? (
            <Assessment
              roll={activeRoll}
              students={students}
              toast={toast}
              go={setRoute}
              refreshStudents={loadContext}
            />
          ) : route === 'recruiter' ? (
            <Recruiter
              opportunities={opportunities}
              toast={toast}
              refreshStudents={loadContext}
              lockedOrg={session.roleCode === 'RECRUITER' ? session.organization : ''}
            />
          ) : (
            <Officer toast={toast} go={setRoute} refreshStudents={loadContext} />
          )}
        </div>
      </main>

      <Toasts items={toasts} onDismiss={dismiss} />
    </div>
  )
}
