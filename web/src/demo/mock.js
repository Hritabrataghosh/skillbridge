// Demo mode: read-only, in-browser stand-in for the Java API.
//
// Why it exists: the front-end is hosted on Vercel, but the API is a Java
// process that Vercel cannot run. Without this, the login screen is the only
// thing a visitor can see. With it, "Open demo" signs you straight into one of
// three demo accounts and every screen renders from a snapshot of real
// responses (src/demo/fixtures.js) captured from the running server.
//
// Everything here is read-only by design — writes throw a plain error object
// that api.js converts into the usual ApiError, so the UI shows a clear toast
// instead of pretending it saved something.

import { FIXTURES } from './fixtures.js'

const FLAG = 'skillbridge.demo'

export const DEMO_ACCOUNTS = {
  STUDENT: {
    roleCode: 'STUDENT',
    role: 'Student',
    name: 'Aarav Mehta',
    email: 'aarav.mehta@student.skillbridge.edu',
    rollNo: '21CSE001',
    organization: null,
    blurb: 'own profile, ranked matches, assessment, applications'
  },
  RECRUITER: {
    roleCode: 'RECRUITER',
    role: 'Recruiter',
    name: 'HR — AyurTech AI Labs',
    email: 'hr@ayurtech.example',
    rollNo: 'AYUR-301',
    organization: 'AyurTech AI Labs',
    blurb: 'postings for one company, explainable shortlist, pipeline'
  },
  OFFICER: {
    roleCode: 'OFFICER',
    role: 'Placement Officer',
    name: 'Placement Cell',
    email: 'tpo@skillbridge.edu',
    rollNo: 'TPO-9001',
    organization: null,
    blurb: 'cohort analytics, every profile, exports, sign-in audit'
  }
}

/** Path of the demo login screen: email → role. */
const BY_EMAIL = Object.fromEntries(
  Object.values(DEMO_ACCOUNTS).map((account) => [account.email, account.roleCode])
)

let role = ''

function remember(value) {
  try {
    if (value) window.sessionStorage.setItem(FLAG, value)
    else window.sessionStorage.removeItem(FLAG)
  } catch (error) {
    /* private mode - the in-memory value still works for this page load */
  }
}

function recall() {
  try {
    return window.sessionStorage.getItem(FLAG) || ''
  } catch (error) {
    return ''
  }
}

export function isDemo() {
  if (!role) role = recall()
  return Boolean(role)
}

export function demoRole() {
  return isDemo() ? role : ''
}

export function startDemo(roleCode) {
  role = DEMO_ACCOUNTS[roleCode] ? roleCode : 'OFFICER'
  remember(role)
  return demoSession()
}

export function stopDemo() {
  role = ''
  remember('')
}

export function demoSession() {
  const account = DEMO_ACCOUNTS[role] || DEMO_ACCOUNTS.OFFICER
  return {
    ...account,
    token: `demo-${account.roleCode.toLowerCase()}`,
    expiresAt: Date.now() + 12 * 60 * 60 * 1000,
    ok: true,
    demo: true
  }
}

/** If these credentials belong to a demo account, return its role code. */
export function demoRoleForCredentials(email, password) {
  const roleCode = BY_EMAIL[String(email || '').trim().toLowerCase()]
  if (!roleCode) return ''
  const account = DEMO_ACCOUNTS[roleCode]
  return String(password || '').trim().toUpperCase() === account.rollNo.toUpperCase() ? roleCode : ''
}

/** Is this email one of the three demo accounts (regardless of password)? */
export function demoAccountFor(email) {
  const roleCode = BY_EMAIL[String(email || '').trim().toLowerCase()]
  return roleCode ? DEMO_ACCOUNTS[roleCode] : null
}

/** Thrown for anything that would need the real API. */
function blocked(what) {
  return {
    demo: true,
    status: 0,
    message:
      `${what} needs the live Java API. This deployment hosts the UI only — ` +
      'the demo is read-only (see docs/deploy-guide.md).'
  }
}

function readOnly() {
  return blocked('Saving changes')
}

function find(path) {
  if (FIXTURES[path]) return FIXTURES[path]
  // tolerate query-order / trailing differences
  const clean = path.replace(/\/$/, '')
  if (FIXTURES[clean]) return FIXTURES[clean]
  const match = Object.keys(FIXTURES).find((key) => key.split('?')[0] === clean.split('?')[0])
  return match ? FIXTURES[match] : null
}

/**
 * Answers one request the way the Java API would.
 * @param {string} path  e.g. "/api/students/21CSE001/matches"
 * @param {object} body  parsed POST body (unused except for auth)
 */
export function mockRequest(path, body, method = 'GET') {
  const clean = path.split('#')[0]
  const [route, query] = clean.split('?')
  const params = new URLSearchParams(query || '')

  /* ---------- auth ---------- */
  if (route === '/api/auth/me') return demoSession()

  if (route === '/api/auth/logout') {
    return { ok: true, demo: true }
  }

  if (route === '/api/auth/login') {
    const email = String(body?.email || '').trim().toLowerCase()
    const password = String(body?.password || '').trim().toUpperCase()
    const roleCode = BY_EMAIL[email]
    if (!roleCode) {
      throw {
        demo: true,
        status: 400,
        message: `The demo only knows the three demo accounts (${Object.keys(DEMO_ACCOUNTS)
          .map((code) => DEMO_ACCOUNTS[code].email)
          .join(', ')}). Use "Open demo" below.`
      }
    }
    const account = DEMO_ACCOUNTS[roleCode]
    if (password !== account.rollNo.toUpperCase()) {
      throw {
        demo: true,
        status: 400,
        message: `Incorrect password for ${email}. In the demo it is ${account.rollNo}.`
      }
    }
    role = roleCode
    remember(role)
    return demoSession()
  }

  if (route === '/api/auth/register') throw blocked('Registration')

  // Everything else that writes (apply, post an opening, move a stage, submit
  // an assessment) is deliberately refused with a plain-English reason.
  if (String(method).toUpperCase() === 'POST') throw readOnly()

  /* ---------- officer-only extras ---------- */
  if (route === '/api/auth/users' || route === '/api/auth/activity') {
    if (demoRole() !== 'OFFICER') {
      throw { demo: true, status: 403, message: 'Only a placement officer can open that.' }
    }
    const data = find(route)
    if (data) return data
  }

  if (route === '/api/reports/export') {
    throw blocked('Exporting a report')
  }

  /* ---------- cohort ---------- */
  if (route === '/api/students') {
    const data = find('/api/students')
    if (data) return data
  }

  if (route === '/api/opportunities') {
    const data = find('/api/opportunities')
    if (data) return data
  }

  if (route === '/api/assessments') {
    const data = find('/api/assessments')
    if (data) return data
  }

  if (route.startsWith('/api/analytics/overview')) {
    const drive = params.get('drive')
    const data = find(drive ? `/api/analytics/overview?drive=${drive}` : '/api/analytics/overview')
    if (data) return data
    const any = find('/api/analytics/overview')
    if (any) return any
  }

  /* ---------- per student ---------- */
  const student = route.match(/^\/api\/students\/([^/]+)(\/matches|\/applications)?$/)
  if (student) {
    const roll = student[1]
    const suffix = student[2] || ''
    const data = find(`/api/students/${roll.toUpperCase()}${suffix}`)
    if (data) return data
    if (suffix) return suffix === '/matches' ? { rollNo: roll, matches: [] } : { applications: [] }
    throw { demo: true, status: 404, message: `The demo snapshot has no profile for ${roll}.` }
  }

  /* ---------- shortlist / pipeline ---------- */
  const shortlist = route.match(/^\/api\/opportunities\/([^/]+)\/(shortlist|pipeline)$/)
  if (shortlist) {
    const data = find(`/api/opportunities/${shortlist[1]}/shortlist`)
    if (data) return data
    throw blocked('Opening that pipeline')
  }

  const detail = route.match(/^\/api\/opportunities\/([^/]+)$/)
  if (detail) {
    const data = find(`/api/opportunities/${detail[1]}`)
    if (data) return data
  }

  const apps = route.match(/^\/api\/applications/)
  if (apps) throw readOnly()

  /* ---------- everything else ---------- */
  const fallback = find(clean)
  if (fallback) return fallback
  throw { demo: true, status: 404, message: `Demo snapshot has no data for ${route}.` }
}
