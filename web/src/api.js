import { isDemo, mockRequest } from './demo/mock.js'

// Fetch wrapper with bearer-token auth.
// The token lives in localStorage when the browser allows it (the sandboxed
// preview iframe does not), and always in memory as a fallback.
// When the UI is deployed separately from the Java API (e.g. Vercel + Render),
// set VITE_API_BASE=https://your-api.onrender.com at build time. Left empty it
// uses relative URLs, which is what the bundled single-service deploy does.
const API_BASE = (import.meta.env?.VITE_API_BASE || '').replace(/\/+$/, '')

export function apiUrl(path) {
  if (!path) return path
  if (/^https?:\/\//i.test(path)) return path
  return `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`
}

const TOKEN_KEY = 'skillbridge.token'
let token = ''
let memoryOnly = false

function readStored() {
  try {
    return window.localStorage.getItem(TOKEN_KEY) || ''
  } catch (error) {
    memoryOnly = true
    return ''
  }
}

export function loadToken() {
  token = readStored()
  return token
}

export function getToken() {
  return token
}

export function setToken(value) {
  token = value || ''
  if (memoryOnly) return
  try {
    if (token) window.localStorage.setItem(TOKEN_KEY, token)
    else window.localStorage.removeItem(TOKEN_KEY)
  } catch (error) {
    memoryOnly = true
  }
}

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

// A static host answers POST /api/* with 405 (Vercel), 501 (python -m http.server)
// or 404; in every case there is no backend behind the origin.
const NO_BACKEND = new Set([0, 404, 405, 501])

async function handle(response, path = '') {
  const text = await response.text()
  let data = {}
  try {
    data = text ? JSON.parse(text) : {}
  } catch (error) {
    data = {}
  }
  if (!response.ok) {
    const apiPath = String(path).startsWith('/api/')
    if (apiPath && NO_BACKEND.has(response.status)) {
      const offline = new ApiError(
        'This deployment hosts the UI only — there is no Java API behind it. ' +
          'Use "Open demo" to explore the portal, or run the API locally (docs/deploy-guide.md).',
        response.status
      )
      offline.offline = true
      throw offline
    }
    throw new ApiError(data.error || `Request failed (${response.status})`, response.status)
  }
  return data
}

function headers(extra = {}) {
  const base = { Accept: 'application/json', ...extra }
  if (token) base.Authorization = `Bearer ${token}`
  return base
}

// A dead/absent API surfaces as a bare "Failed to fetch", which is confusing.
// Say what is actually wrong so a static-only deployment is self-explanatory.
const OFFLINE_MESSAGE =
  'Cannot reach the SkillBridge API. This UI is deployed, but the Java API is not running at ' +
  (API_BASE || 'this address') +
  ' — start it locally or deploy it (see docs/deploy-guide.md) and set VITE_API_BASE.'

function send(path, options) {
  return fetch(apiUrl(path), options)
    .catch(() => {
      const offline = new ApiError(OFFLINE_MESSAGE, 0)
      offline.offline = true
      throw offline
    })
    .then((response) => handle(response, path))
}

// Demo mode (static hosting, no Java API) answers from an in-browser snapshot.
function demo(path, body, method = 'GET') {
  return new Promise((resolve, reject) => {
    try {
      resolve(mockRequest(path, body, method))
    } catch (problem) {
      reject(problem instanceof ApiError ? problem : new ApiError(problem.message, problem.status ?? 0))
    }
  })
}

export function apiGet(path) {
  if (isDemo()) return demo(path)
  return send(path, { headers: headers() })
}

export function apiPost(path, body) {
  if (isDemo()) return demo(path, body, 'POST')
  return send(path, {
    method: 'POST',
    headers: headers({ 'Content-Type': 'application/json' }),
    body: JSON.stringify(body ?? {})
  })
}

export const money = (value) =>
  value > 0 ? `Rs ${value.toLocaleString('en-IN')}/mo` : 'Unpaid / academic'

export const scoreTone = (score) => (score >= 80 ? 'good' : score >= 60 ? 'warn' : 'bad')

export const tierClass = (tier) =>
  tier === 'Ready' ? 'good' : tier === 'Almost Ready' ? 'warn' : 'bad'

export const initials = (name = '') =>
  name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase() || 'SB'

export const statusTone = (code) =>
  code === 'SELECTED'
    ? 'good'
    : code === 'REJECTED'
      ? 'bad'
      : code === 'INTERVIEW' || code === 'SHORTLISTED'
        ? 'accent'
        : 'warn'
