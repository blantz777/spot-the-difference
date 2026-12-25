// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

// Spot the Difference's page: today's puzzle (tap a difference in either picture), the puzzles of
// earlier days, and for the owner a form to have one painted now and the wait while it is.
// Everyone plays every puzzle; only the owner (a browser on the app's own machine) makes or deletes one.

const PANELS = ['home', 'working', 'puzzle']
const PENDING_KEY = 'spotdifference.pending'
export const POLL_MS = 3000
/** How long the mark of a tap that found nothing stays. */
export const MISS_MS = 700
/** How far outside a difference's ring a tap still counts, as a share of the picture's width. */
export const SLACK = 0.012

const el = id => document.getElementById(id)
const sleep = ms => new Promise(r => setTimeout(r, ms))

/**
 * A path of this app, from the folder its page is served in: "/api/puzzles" at the top of a
 * site, "/spot/api/puzzles" behind a reverse proxy that serves the app under "/spot/".
 */
export function api(path, base = document.baseURI) {
  const url = new URL(path, base)
  return url.pathname + url.search
}

function escHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;')
    .replace(/>/g, '&gt;').replace(/"/g, '&quot;')
}

/** "1:05" for 65 seconds. */
export function clock(seconds) {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}

let levels = []
let scene = null
let level = null
let current = null
let found = new Set()
let shown = false
let run = 0
let ticker = null
let puzzles = []
/** What /api/today last said: the day, and where today's puzzle is. */
let today = { day: '', stage: 'NONE' }

function panel(name) {
  for (const p of PANELS) el(`panel-${p}`).classList.toggle('hidden', p !== name)
  // An error belongs to the page it came up on.
  el('error-box').classList.add('hidden')
  el('confetti').innerHTML = ''
  window.scrollTo(0, 0)
}

function showError(message) {
  el('error-box').textContent = `⚠ ${message}`
  el('error-box').classList.remove('hidden')
  window.scrollTo(0, 0)
}

function remember(id) {
  try {
    if (id) localStorage.setItem(PENDING_KEY, id)
    else localStorage.removeItem(PENDING_KEY)
  } catch { /* a browser that keeps nothing just doesn't pick the wait up again */ }
}

function pending() {
  try { return localStorage.getItem(PENDING_KEY) } catch { return null }
}

/** The body of a reply as JSON; an empty object when it has none. */
async function body(res) {
  try { return await res.json() || {} } catch { return {} }
}

/** Puts a puzzle's id in the page's address, so the address brings the puzzle back; null takes it out. */
function address(id) {
  const url = new URL(window.location.href)
  if (id) url.searchParams.set('p', id)
  else url.searchParams.delete('p')
  window.history.replaceState(null, '', url)
}

// ── The form ─────────────────────────────────────────────────────────────────

function ready() {
  el('btn-make').disabled = !(scene && level)
}

function choose(id) {
  scene = id
  for (const b of el('scenes').children) b.classList.toggle('selected', b.dataset.id === id)
  ready()
}

function grade(id) {
  level = id
  for (const b of el('levels').children) b.classList.toggle('selected', b.dataset.id === id)
  el('level-hint').textContent = levels.find(l => l.id === id).hint
  ready()
}

/** What the top of the list says about today's puzzle while it isn't there to play. */
function note() {
  if (today.stage === 'DONE') return ''
  if (today.stage === 'NONE') return 'Today’s puzzle isn’t painted yet. Here are the earlier ones.'
  return today.found > 0
    ? `Today’s puzzle is being painted: ${today.found} of ${today.wanted} differences so far. Here are the earlier ones.`
    : 'Today’s puzzle is being painted. Here are the earlier ones.'
}

/** The list of puzzles; for the owner with the form to make one. */
function home() {
  run++
  rest()
  current = null
  address(null)
  el('today-note').textContent = note()
  el('today-note').classList.toggle('hidden', !note())
  panel('home')
  ready()
  return loadWall()
}

/** Asks where today's puzzle is. */
async function ask() {
  try {
    const res = await fetch(api('api/today'))
    if (!res.ok) throw new Error()
    today = await res.json()
  } catch {
    today = { day: '', stage: 'NONE' }
  }
}

async function make(e) {
  e.preventDefault()
  el('btn-make').disabled = true
  try {
    const res = await fetch(api('api/puzzles'), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ scene, level, title: el('title').value.trim() }),
    })
    const made = await body(res)
    if (!res.ok) throw new Error(made.error || 'The puzzle couldn’t be started. Please try again.')
    remember(made.id)
    await wait(made.id)
  } catch (err) {
    ready()
    showError(err instanceof TypeError ? 'Spot the Difference isn’t answering. Please try again in a minute.' : err.message)
  }
}

// ── The wait ─────────────────────────────────────────────────────────────────

function working(job) {
  el('working-title').textContent = job.stage === 'WAITING' && job.ahead > 0
    ? `Waiting for the painter… ${job.ahead} ahead of you`
    : 'Painting your puzzle…'
  el('working-sub').textContent = job.found > 0
    ? `${job.found} of ${job.wanted} differences so far. You can leave this page open.`
    : 'A few minutes: the scene is painted first, then once more for every change. You can leave this page open.'
  if (ticker === null) {
    const began = Date.now()
    el('elapsed').textContent = clock(0)
    ticker = setInterval(() => {
      el('elapsed').textContent = clock(Math.round((Date.now() - began) / 1000))
    }, 1000)
    panel('working')
  }
}

function rest() {
  clearInterval(ticker)
  ticker = null
}

/** Follows a puzzle until it is done or has failed. */
async function wait(id) {
  const mine = ++run
  working({ stage: 'WAITING' })
  let misses = 0
  while (mine === run) {
    let job = null
    try {
      const res = await fetch(api(`api/puzzles/${id}`))
      if (res.status === 404) job = { stage: 'FAILED', error: 'That puzzle is gone. Please make another.' }
      else if (res.ok) job = await res.json()
    } catch { /* counted below */ }
    if (mine !== run) return
    if (!job) {
      // The service may be restarting: a few misses in a row are waited out.
      if (++misses >= 5) job = { stage: 'FAILED', error: 'Spot the Difference isn’t answering. Please try again in a minute.' }
    } else {
      misses = 0
    }
    if (job?.stage === 'DONE') {
      remember(null)
      rest()
      return show(job)
    }
    if (job?.stage === 'FAILED') {
      remember(null)
      rest()
      await home()
      return showError(job.error)
    }
    if (job) working(job)
    await sleep(POLL_MS)
  }
}

// ── A puzzle ─────────────────────────────────────────────────────────────────

/**
 * Which difference a tap found.
 *
 * @param spots the puzzle's differences: x, y (shares of width and height) and r (share of width)
 * @param taken the numbers of those found already
 * @param x the tap, as a share of the picture's width
 * @param y the tap, as a share of its height
 * @param shape the picture's height over its width
 * @returns the difference's number, or -1
 */
export function hit(spots, taken, x, y, shape) {
  return spots.findIndex((s, i) =>
    !taken.has(i) && Math.hypot(x - s.x, (y - s.y) * shape) <= s.r + SLACK)
}

/** "Tuesday, December 15" for "2026-12-15". */
export function longDate(day) {
  return new Date(`${day}T12:00:00`).toLocaleDateString('en-US', { weekday: 'long', month: 'long', day: 'numeric' })
}

/** What a puzzle is besides its title: today's, an earlier day's, or one made by hand. */
function kind(puzzle) {
  if (!puzzle.day) return 'Made at home'
  return puzzle.day === today.day ? 'Today’s puzzle' : longDate(puzzle.day)
}

function pics() {
  return [el('pic-first'), el('pic-second')]
}

/** Rings a difference in both pictures. */
function ring(i, kind) {
  const s = current.spots[i]
  for (const pic of pics()) {
    const r = document.createElement('span')
    r.className = `ring ${kind}`.trim()
    r.style.left = `${s.x * 100}%`
    r.style.top = `${s.y * 100}%`
    r.style.width = `${s.r * 200}%`
    pic.appendChild(r)
  }
}

/** How many pieces of paper fall when a puzzle is finished, and how many colours they take in turn. */
export const PIECES = 60
export const TINTS = 8

function tell() {
  const all = current.spots.length
  el('dots').innerHTML = current.spots.map((_, i) => `<span class="dot${i < found.size ? ' on' : ''}"></span>`).join('')
  el('status').textContent = shown ? 'Here they all are.' : `${found.size} of ${all} found`
  // Found, not shown: only the player's own finds are cheered.
  const done = !shown && found.size === all
  // Said above the pictures, and again below them, over the buttons.
  for (const id of ['done', 'done-foot']) {
    el(`${id}-sub`).textContent = `All ${all} differences. Well done!`
    el(id).classList.toggle('hidden', !done)
  }
  if (!done) el('confetti').innerHTML = ''
}

/** Drops paper over the page. Spread by the piece's number, not by chance: across the page, a few at a time. */
function paper() {
  el('confetti').innerHTML = Array.from({ length: PIECES }, (_, i) =>
    `<i data-tint="${i % TINTS}" style="left:${(i * 37) % 100}%;animation-delay:${(i % 12) * 70}ms;animation-duration:${1800 + (i % 7) * 220}ms"></i>`).join('')
}

function restart() {
  found = new Set()
  shown = false
  for (const mark of document.querySelectorAll('.ring, .miss')) mark.remove()
  tell()
}

function show(puzzle) {
  current = puzzle
  el('img-first').src = api(`api/puzzles/${puzzle.id}/first`)
  el('img-second').src = api(`api/puzzles/${puzzle.id}/second`)
  el('puzzle-title').textContent = puzzle.title
  el('puzzle-day').textContent = `${kind(puzzle)} · ${puzzle.spots.length} differences`
  // Only the owner deletes a puzzle; everyone may play it.
  el('btn-delete').classList.toggle('hidden', !puzzle.mine)
  restart()
  address(puzzle.id)
  panel('puzzle')
}

function tap(e) {
  const pic = e.currentTarget
  const box = pic.getBoundingClientRect()
  const x = (e.clientX - box.left) / box.width
  const y = (e.clientY - box.top) / box.height
  const i = hit(current.spots, found, x, y, box.height / box.width)
  if (i >= 0) {
    found.add(i)
    ring(i, '')
    tell()
    if (found.size === current.spots.length) paper()
    return
  }
  const mark = document.createElement('span')
  mark.className = 'miss'
  mark.textContent = '×'
  mark.style.left = `${x * 100}%`
  mark.style.top = `${y * 100}%`
  pic.appendChild(mark)
  setTimeout(() => mark.remove(), MISS_MS)
}

/** Rings every difference not found yet. */
function reveal() {
  current.spots.forEach((_, i) => {
    if (found.has(i)) return
    found.add(i)
    ring(i, 'shown')
    shown = true
  })
  tell()
}

async function remove() {
  if (!window.confirm(`Delete “${current.title}”? This can’t be undone.`)) return
  try {
    const res = await fetch(api(`api/puzzles/${current.id}`), { method: 'DELETE' })
    if (!res.ok && res.status !== 404) throw new Error()
    await ask()
    await home()
  } catch {
    showError('The puzzle couldn’t be deleted. Please try again.')
  }
}

// ── The wall ─────────────────────────────────────────────────────────────────

async function loadWall() {
  try {
    const res = await fetch(api('api/puzzles'))
    if (!res.ok) throw new Error()
    puzzles = await res.json()
  } catch {
    puzzles = []
  }
  el('wall').innerHTML = puzzles.map(p => `
    <button type="button" class="wall-puzzle" data-id="${escHtml(p.id)}">
      <img loading="lazy" alt="" src="${escHtml(api(`api/puzzles/${p.id}/first`))}" />
      <span>${escHtml(p.title)}<small>${escHtml(kind(p))}</small></span>
    </button>`).join('')
}

// ── Start ────────────────────────────────────────────────────────────────────

export async function start() {
  el('puzzle-form').addEventListener('submit', make)
  el('scenes').addEventListener('click', e => {
    const b = e.target.closest('.choice')
    if (b) choose(b.dataset.id)
  })
  el('levels').addEventListener('click', e => {
    const b = e.target.closest('.choice')
    if (b) grade(b.dataset.id)
  })
  el('wall').addEventListener('click', e => {
    const b = e.target.closest('.wall-puzzle')
    const puzzle = b && puzzles.find(p => p.id === b.dataset.id)
    if (puzzle) show(puzzle)
  })
  for (const pic of pics()) pic.addEventListener('click', tap)
  for (const id of ['btn-more', 'btn-again']) {
    el(id).addEventListener('click', async () => {
      await ask()
      await home()
    })
  }
  el('btn-restart').addEventListener('click', restart)
  el('btn-reveal').addEventListener('click', reveal)
  el('btn-print').addEventListener('click', () => window.print())
  el('btn-delete').addEventListener('click', remove)
  try {
    const res = await fetch(api('api/choices'))
    if (!res.ok) throw new Error()
    const choices = await res.json()
    levels = choices.levels
    // Only the owner has puzzles painted on the spot.
    el('puzzle-form').classList.toggle('hidden', !choices.make)
    el('title').maxLength = choices.limits.title
    el('scenes').innerHTML = choices.scenes.map(s => `
      <button type="button" class="choice" data-id="${escHtml(s.id)}"><span class="choice-emoji">${escHtml(s.emoji)}</span>${escHtml(s.label)}</button>`).join('')
    el('levels').innerHTML = levels.map(l => `
      <button type="button" class="choice" data-id="${escHtml(l.id)}">${escHtml(l.label)}</button>`).join('')
    grade(levels[Math.floor(levels.length / 2)].id)
  } catch {
    showError('Spot the Difference isn’t answering. Please reload the page in a minute.')
    return
  }
  await ask()
  // A puzzle named in the address comes first, then one this browser was waiting for, then today's.
  const asked = new URLSearchParams(window.location.search).get('p') || pending()
  if (asked) await wait(asked)
  else if (today.stage === 'DONE') show(today)
  else await home()
}
