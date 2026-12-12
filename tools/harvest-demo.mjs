/**
 * Re-captures the demo-mode snapshot (web/src/demo/fixtures.js) from a running
 * Java API. Only needed when you change the seed data or add endpoints.
 *
 *   1. start the API:      java -cp "out:lib/*" com.skillbridge.web.ApiServer 8080
 *   2. cd web && npm i -D playwright && npx playwright install chromium
 *   3. from the project root:  node tools/harvest-demo.mjs
 *
 * The script signs in as each demo role, walks every screen, and records the GET
 * responses. Writes (apply, post, stage change) are never captured - the demo is
 * read-only by design.
 */
import { chromium } from 'playwright'
import fs from 'fs'
import path from 'path'

const BASE = process.env.SKILLBRIDGE_BASE || 'http://localhost:8080'
const OUT = path.join('web', 'src', 'demo', 'fixtures.js')
const ACCOUNTS = [
  { label: 'student', email: 'aarav.mehta@student.skillbridge.edu', password: '21CSE001' },
  { label: 'recruiter', email: 'hr@ayurtech.example', password: 'AYUR-301' },
  { label: 'officer', email: 'tpo@skillbridge.edu', password: 'TPO-9001' }
]
const SKIP = ['/api/auth/login', '/api/auth/logout', '/api/auth/me']

const login = async (email, password) => {
  const response = await fetch(`${BASE}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password })
  })
  if (!response.ok) throw new Error(`login failed for ${email}: ${response.status}`)
  return response.json()
}

const captured = {}
const browser = await chromium.launch()

for (const account of ACCOUNTS) {
  const session = await login(account.email, account.password)
  const context = await browser.newContext({ viewport: { width: 1440, height: 950 } })
  const page = await context.newPage()
  page.on('response', async (response) => {
    const url = response.url()
    if (!url.includes('/api/') || response.request().method() !== 'GET') return
    if (SKIP.some((skip) => url.includes(skip))) return
    try {
      captured[url.replace(BASE, '')] = await response.json()
    } catch (error) {
      /* not JSON - skip */
    }
  })

  await page.goto(BASE, { waitUntil: 'networkidle' })
  await page.evaluate((token) => window.localStorage.setItem('skillbridge.token', token), session.token)
  await page.reload({ waitUntil: 'networkidle' })
  await page.waitForTimeout(800)

  for (const label of await page.locator('.nav-item').allTextContents()) {
    await page.locator('.nav-item', { hasText: label.trim() }).click()
    await page.waitForTimeout(900)
    // cycle every dropdown so every query variant (e.g. ?drive=OPP-00x) is captured
    const selects = page.locator('select')
    for (let i = 0; i < (await selects.count()); i++) {
      const select = selects.nth(i)
      const values = await select.locator('option').evaluateAll((options) =>
        options.map((option) => option.value).filter(Boolean)
      )
      for (const value of values) {
        await select.selectOption(value).catch(() => {})
        await page.waitForTimeout(400)
      }
    }
  }
  await context.close()
  console.log(`${account.label}: ${Object.keys(captured).length} endpoints so far`)
}

await browser.close()

const header =
  '// Snapshot of the real Java API responses, captured from a running server.\n' +
  '// Used by demo mode so the UI is fully browsable on a static host (Vercel)\n' +
  '// where the Java backend is not running. Read-only: nothing here writes.\n' +
  '/* eslint-disable */\n'
fs.writeFileSync(OUT, header + 'export const FIXTURES = ' + JSON.stringify(captured) + '\n')
console.log(`\nwrote ${OUT}: ${Object.keys(captured).length} endpoints, ` +
  `${Math.round(fs.statSync(OUT).size / 1024)} KB`)
