// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { vi } from 'vitest'

const html = readFileSync(resolve(__dirname, '../index.html'), 'utf8')
const markup = html.slice(html.indexOf('<body>') + 6, html.indexOf('<script'))

export const CHOICES = {
  scenes: [{ id: 'farm', label: 'On the farm', emoji: '🚜' }, { id: 'sea', label: 'Under the sea', emoji: '🐠' }],
  levels: [
    { id: 'easy', label: 'Easy', differences: 4, hint: 'Four differences.' },
    { id: 'medium', label: 'Medium', differences: 6, hint: 'Six differences.' },
    { id: 'hard', label: 'Hard', differences: 8, hint: 'Eight differences.' },
  ],
  limits: { title: 60 },
  make: true,
}

/** A finished puzzle with two differences: one left of the middle, one at the bottom right. */
export const PUZZLE = {
  id: 'abc',
  stage: 'DONE',
  scene: 'farm',
  level: 'easy',
  title: 'On the farm',
  day: '2026-12-14',
  spots: [{ x: 0.25, y: 0.5, r: 0.1 }, { x: 0.8, y: 0.8, r: 0.05 }],
  mine: false,
}

export const TODAY = { day: '2026-12-14', ...PUZZLE }

/** A fetch Response stand-in. */
export function reply(body, { status = 200 } = {}) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: () => (body instanceof Error ? Promise.reject(body) : Promise.resolve(body)),
  }
}

/**
 * Fresh page + fresh module state. `routes` maps "METHOD path" to a reply, an Error (the fetch
 * fails), an array of those used in turn (the last one repeats), or a function (url, init) => reply.
 * /api/choices, a /api/today without a puzzle and an empty /api/puzzles are answered unless a
 * route says otherwise. `at` is the page's address.
 */
export async function boot(routes = {}, at = '/') {
  document.body.innerHTML = markup
  window.history.replaceState(null, '', at)
  const all = {
    'GET /api/choices': reply(CHOICES),
    'GET /api/today': reply({ day: '2026-12-14', stage: 'NONE' }),
    'GET /api/puzzles': reply([]),
    ...routes,
  }
  const turns = {}
  const fetchMock = vi.fn(async (url, init = {}) => {
    const key = `${init.method || 'GET'} ${url}`
    if (!(key in all)) throw new Error(`unexpected fetch ${key}`)
    let r = all[key]
    if (Array.isArray(r)) {
      turns[key] = turns[key] ?? 0
      r = r[Math.min(turns[key]++, r.length - 1)]
    }
    if (r instanceof Error) throw r
    return typeof r === 'function' ? r(url, init) : r
  })
  vi.stubGlobal('fetch', fetchMock)
  window.scrollTo = vi.fn()
  window.print = vi.fn()
  // Every picture is 400 by 300 on the page, at its top left corner.
  for (const pic of document.querySelectorAll('.pic')) {
    pic.getBoundingClientRect = () => ({ left: 0, top: 0, width: 400, height: 300 })
  }
  vi.resetModules()
  const app = await import('../src/app.js')
  await app.start()
  return { app, fetchMock }
}

export const $ = id => document.getElementById(id)
export const visible = id => !$(id).classList.contains('hidden')
export const text = id => $(id).textContent

export function type(id, value) {
  $(id).value = value
  $(id).dispatchEvent(new Event('input', { bubbles: true }))
}

export const submit = id => $(id).dispatchEvent(new Event('submit', { bubbles: true, cancelable: true }))

/** Lets pending promise callbacks run. */
export const flush = async () => {
  for (let i = 0; i < 30; i++) await Promise.resolve()
}

/** Taps a picture at a point given as shares of its width and height. */
export function tap(id, x, y) {
  $(id).dispatchEvent(new MouseEvent('click', { bubbles: true, clientX: x * 400, clientY: y * 300 }))
}

/** Picks a scene or a level by its id. */
export const pick = (box, id) => document.querySelector(`#${box} [data-id="${id}"]`).click()

/** The calls made to a "METHOD path". */
export const calls = (fetchMock, method, url) =>
  fetchMock.mock.calls.filter(c => c[0] === url && (c[1]?.method || 'GET') === method)
