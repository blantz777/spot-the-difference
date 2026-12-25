// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { afterEach, describe, expect, it, vi } from 'vitest'
import { $, CHOICES, PUZZLE, TODAY, boot, calls, flush, pick, reply, submit, tap, text, type, visible } from './helpers.js'

afterEach(() => {
  vi.useRealTimers()
})

const rings = () => document.querySelectorAll('.ring')
const dotsOn = () => document.querySelectorAll('.dot.on').length

describe('small things', () => {
  it('finds paths from the folder the page is served in', async () => {
    const { app } = await boot()
    expect(app.api('api/puzzles', 'https://site.example/')).toBe('/api/puzzles')
    expect(app.api('api/puzzles/a/first', 'https://site.example/spot/')).toBe('/spot/api/puzzles/a/first')
    expect(app.api('api/today?x=1', 'https://site.example/spot/')).toBe('/spot/api/today?x=1')
    expect(app.api('api/today')).toBe('/api/today')
  })

  it('shows seconds as a clock', async () => {
    const { app } = await boot()
    expect(app.clock(0)).toBe('0:00')
    expect(app.clock(65)).toBe('1:05')
    expect(app.clock(600)).toBe('10:00')
  })

  it('writes a day out', async () => {
    const { app } = await boot()
    expect(app.longDate('2026-12-13')).toBe('Sunday, December 13')
    expect(app.longDate('2027-01-01')).toBe('Friday, January 1')
  })

  it('knows which difference a tap found', async () => {
    const { app } = await boot()
    const spots = PUZZLE.spots
    const none = new Set()
    expect(app.hit(spots, none, 0.25, 0.5, 0.75)).toBe(0)
    expect(app.hit(spots, none, 0.8, 0.8, 0.75)).toBe(1)
    expect(app.hit(spots, none, 0.5, 0.5, 0.75)).toBe(-1)
    // Up to the ring's edge and a little past it, measured in widths both ways.
    expect(app.hit(spots, none, 0.25 + 0.1 + app.SLACK - 0.0001, 0.5, 0.75)).toBe(0)
    expect(app.hit(spots, none, 0.25 + 0.1 + app.SLACK + 0.0001, 0.5, 0.75)).toBe(-1)
    expect(app.hit(spots, none, 0.25, 0.5 + 0.14, 0.75)).toBe(0)
    expect(app.hit(spots, none, 0.25, 0.5 + 0.16, 0.75)).toBe(-1)
    expect(app.hit(spots, none, 0.25, 0.5 + 0.16, 0.5)).toBe(0)
    // One found already is not found again.
    expect(app.hit(spots, new Set([0]), 0.25, 0.5, 0.75)).toBe(-1)
    expect(app.hit(spots, new Set([0]), 0.8, 0.8, 0.75)).toBe(1)
  })
})

describe('today’s puzzle', () => {
  it('opens on today’s puzzle when it is painted', async () => {
    const { fetchMock } = await boot({ 'GET /api/today': reply(TODAY) })
    expect(visible('panel-puzzle')).toBe(true)
    expect(visible('panel-home')).toBe(false)
    expect(text('puzzle-title')).toBe('On the farm')
    expect(text('puzzle-day')).toBe('Today’s puzzle · 2 differences')
    expect($('img-first').getAttribute('src')).toBe('/api/puzzles/abc/first')
    expect($('img-second').getAttribute('src')).toBe('/api/puzzles/abc/second')
    expect(text('status')).toBe('0 of 2 found')
    expect(document.querySelectorAll('.dot').length).toBe(2)
    expect(dotsOn()).toBe(0)
    expect(visible('btn-delete')).toBe(false)
    expect(window.location.search).toBe('?p=abc')
    expect(calls(fetchMock, 'GET', '/api/puzzles').length).toBe(0)
  })

  it('rings a difference tapped in either picture, in both', async () => {
    await boot({ 'GET /api/today': reply(TODAY) })
    tap('pic-second', 0.25, 0.5)
    expect(rings().length).toBe(2)
    expect($('pic-first').querySelector('.ring').style.left).toBe('25%')
    expect($('pic-first').querySelector('.ring').style.top).toBe('50%')
    expect($('pic-second').querySelector('.ring').style.width).toBe('20%')
    expect($('pic-first').querySelector('.ring').className).toBe('ring')
    expect(text('status')).toBe('1 of 2 found')
    expect(dotsOn()).toBe(1)

    tap('pic-first', 0.8, 0.8)
    expect(rings().length).toBe(4)
    expect(text('status')).toBe('2 of 2 found')
    expect(dotsOn()).toBe(2)
  })

  it('cheers when the last difference is found', async () => {
    const { app } = await boot({ 'GET /api/today': reply(TODAY) })
    tap('pic-second', 0.25, 0.5)
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
    tap('pic-first', 0.8, 0.8)
    expect(visible('done')).toBe(true)
    expect(text('done-sub')).toBe('All 2 differences. Well done!')
    // The same again at the foot, between the pictures and the buttons
    expect(visible('done-foot')).toBe(true)
    expect(text('done-foot-sub')).toBe('All 2 differences. Well done!')
    expect($('done-foot').previousElementSibling.id).toBe('how')
    expect($('done-foot').nextElementSibling.className).toBe('action-row')
    const pieces = [...$('confetti').children]
    expect([app.PIECES, app.TINTS]).toEqual([60, 8])
    expect(pieces).toHaveLength(60)
    expect(pieces[9].dataset.tint).toBe('1')
    expect(pieces[3].style.left).toBe('11%')
    expect(pieces[13].style.animationDelay).toBe('70ms')
    expect(pieces[8].style.animationDuration).toBe('2020ms')
    // Nothing is left to show: the cheer stays.
    $('btn-reveal').click()
    expect(visible('done')).toBe(true)
    expect($('confetti').children[0]).toBe(pieces[0])

    $('btn-restart').click()
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
  })

  it('does not cheer for differences it was asked to show', async () => {
    await boot({ 'GET /api/today': reply(TODAY) })
    tap('pic-first', 0.25, 0.5)
    $('btn-reveal').click()
    expect(visible('done')).toBe(false)
    expect(visible('done-foot')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
  })

  it('goes to the other puzzles from the cheer, the paper put away', async () => {
    const { fetchMock } = await boot({ 'GET /api/today': reply(TODAY) })
    tap('pic-first', 0.25, 0.5)
    tap('pic-first', 0.8, 0.8)
    $('btn-again').click()
    await flush()
    expect(visible('panel-home')).toBe(true)
    expect($('confetti').children).toHaveLength(0)
    expect(calls(fetchMock, 'GET', '/api/today').length).toBe(2)
  })

  it('marks a tap that found nothing, for a moment', async () => {
    await boot({ 'GET /api/today': reply(TODAY) })
    vi.useFakeTimers()
    tap('pic-first', 0.6, 0.2)
    const mark = $('pic-first').querySelector('.miss')
    expect(mark.textContent).toBe('×')
    expect(mark.style.left).toBe('60%')
    expect(mark.style.top).toBe('20%')
    expect($('pic-second').querySelector('.miss')).toBeNull()
    expect(text('status')).toBe('0 of 2 found')
    vi.advanceTimersByTime(699)
    expect(document.querySelectorAll('.miss').length).toBe(1)
    vi.advanceTimersByTime(1)
    expect(document.querySelectorAll('.miss').length).toBe(0)

    // A difference found already is a miss the second time.
    tap('pic-first', 0.25, 0.5)
    tap('pic-first', 0.25, 0.5)
    expect(rings().length).toBe(2)
    expect(document.querySelectorAll('.miss').length).toBe(1)
  })

  it('shows the rest when asked, and starts over', async () => {
    await boot({ 'GET /api/today': reply(TODAY) })
    tap('pic-first', 0.25, 0.5)
    $('btn-reveal').click()
    expect(rings().length).toBe(4)
    expect(document.querySelectorAll('.ring.shown').length).toBe(2)
    expect($('pic-first').querySelector('.ring.shown').style.left).toBe('80%')
    expect(text('status')).toBe('Here they all are.')
    expect(dotsOn()).toBe(2)

    tap('pic-first', 0.6, 0.2)
    $('btn-restart').click()
    expect(rings().length).toBe(0)
    expect(document.querySelectorAll('.miss').length).toBe(0)
    expect(text('status')).toBe('0 of 2 found')
    expect(dotsOn()).toBe(0)
    // After starting over, finding them all is the player's own doing again.
    tap('pic-first', 0.25, 0.5)
    tap('pic-first', 0.8, 0.8)
    expect(text('status')).toBe('2 of 2 found')
    // Nothing is left to show.
    $('btn-reveal').click()
    expect(text('status')).toBe('2 of 2 found')
    expect(document.querySelectorAll('.ring.shown').length).toBe(0)
  })

  it('prints', async () => {
    await boot({ 'GET /api/today': reply(TODAY) })
    $('btn-print').click()
    expect(window.print).toHaveBeenCalledTimes(1)
  })
})

describe('the list of puzzles', () => {
  const EARLIER = { ...PUZZLE, id: 'old', title: 'At the <beach>', day: '2026-12-13' }
  const HANDMADE = { ...PUZZLE, id: 'ours', title: 'Ours & "yours"', day: '', mine: true }

  it('opens on the list while today’s puzzle is not painted', async () => {
    const { fetchMock } = await boot({ 'GET /api/puzzles': reply([EARLIER, HANDMADE]) })
    expect(visible('panel-home')).toBe(true)
    expect(visible('panel-puzzle')).toBe(false)
    expect(text('today-note')).toBe('Today’s puzzle isn’t painted yet. Here are the earlier ones.')
    expect(visible('today-note')).toBe(true)
    expect(window.location.search).toBe('')
    const cards = document.querySelectorAll('.wall-puzzle')
    expect(cards.length).toBe(2)
    expect(cards[0].querySelector('img').getAttribute('src')).toBe('/api/puzzles/old/first')
    expect(cards[0].querySelector('span').innerHTML).toBe('At the &lt;beach&gt;<small>Sunday, December 13</small>')
    expect(cards[1].querySelector('span').innerHTML).toBe('Ours &amp; "yours"<small>Made at home</small>')
    expect(calls(fetchMock, 'GET', '/api/puzzles').length).toBe(1)
  })

  it('says how far today’s puzzle is', async () => {
    await boot({ 'GET /api/today': reply({ day: '2026-12-14', stage: 'PAINTING', found: 3, wanted: 8 }) })
    expect(text('today-note')).toBe('Today’s puzzle is being painted: 3 of 8 differences so far. Here are the earlier ones.')
    await boot({ 'GET /api/today': reply({ day: '2026-12-14', stage: 'WAITING', found: 0, wanted: 8 }) })
    expect(text('today-note')).toBe('Today’s puzzle is being painted. Here are the earlier ones.')
  })

  it('takes no answer about today as no puzzle today', async () => {
    await boot({ 'GET /api/today': reply({}, { status: 500 }) })
    expect(text('today-note')).toBe('Today’s puzzle isn’t painted yet. Here are the earlier ones.')
    await boot({ 'GET /api/today': new TypeError('down') })
    expect(visible('panel-home')).toBe(true)
  })

  it('shows an empty list when the puzzles can’t be fetched', async () => {
    await boot({ 'GET /api/puzzles': reply({}, { status: 500 }) })
    expect(document.querySelectorAll('.wall-puzzle').length).toBe(0)
    await boot({ 'GET /api/puzzles': new TypeError('down') })
    expect(document.querySelectorAll('.wall-puzzle').length).toBe(0)
  })

  it('opens a puzzle from the list and comes back to it', async () => {
    const { fetchMock } = await boot({
      'GET /api/today': [reply({ day: '2026-12-14', stage: 'NONE' }), reply(TODAY)],
      'GET /api/puzzles': reply([TODAY, EARLIER, HANDMADE]),
    })
    document.querySelectorAll('.wall-puzzle')[1].querySelector('img').click()
    expect(visible('panel-puzzle')).toBe(true)
    expect(text('puzzle-title')).toBe('At the <beach>')
    expect(text('puzzle-day')).toBe('Sunday, December 13 · 2 differences')
    expect(window.location.search).toBe('?p=old')
    tap('pic-first', 0.25, 0.5)

    $('btn-more').click()
    await flush()
    expect(visible('panel-home')).toBe(true)
    expect(window.location.search).toBe('')
    expect(calls(fetchMock, 'GET', '/api/today').length).toBe(2)
    // Today's puzzle is there now: nothing to say about it, and it heads the list.
    expect(visible('today-note')).toBe(false)
    expect(document.querySelector('.wall-puzzle small').textContent).toBe('Today’s puzzle')

    // Another puzzle starts with nothing found.
    document.querySelectorAll('.wall-puzzle')[2].click()
    expect(text('puzzle-day')).toBe('Made at home · 2 differences')
    expect(rings().length).toBe(0)
    expect(text('status')).toBe('0 of 2 found')
    expect(visible('btn-delete')).toBe(true)
  })

  it('ignores a click beside the puzzles or on one it doesn’t know', async () => {
    await boot({ 'GET /api/puzzles': reply([EARLIER]) })
    $('wall').click()
    expect(visible('panel-home')).toBe(true)
    document.querySelector('.wall-puzzle').dataset.id = 'gone'
    document.querySelector('.wall-puzzle').click()
    expect(visible('panel-home')).toBe(true)
  })

  it('opens the puzzle its address names', async () => {
    const { fetchMock } = await boot({ 'GET /api/today': reply(TODAY), 'GET /api/puzzles/old': reply({ ...EARLIER, stage: 'DONE' }) }, '/?p=old')
    expect(visible('panel-puzzle')).toBe(true)
    expect(text('puzzle-title')).toBe('At the <beach>')
    expect(text('puzzle-day')).toBe('Sunday, December 13 · 2 differences')
    expect(calls(fetchMock, 'GET', '/api/puzzles/old').length).toBe(1)
  })

  it('says so when the puzzle its address names is gone', async () => {
    await boot({ 'GET /api/puzzles/old': reply({}, { status: 404 }) }, '/?p=old')
    expect(visible('panel-home')).toBe(true)
    expect(text('error-box')).toBe('⚠ That puzzle is gone. Please make another.')
    expect(visible('error-box')).toBe(true)
    expect(window.location.search).toBe('')
  })
})

describe('deleting a puzzle', () => {
  const MINE = { ...TODAY, mine: true }

  it('asks first', async () => {
    const { fetchMock } = await boot({ 'GET /api/today': reply(MINE) })
    window.confirm = vi.fn(() => false)
    $('btn-delete').click()
    await flush()
    expect(window.confirm).toHaveBeenCalledWith('Delete “On the farm”? This can’t be undone.')
    expect(calls(fetchMock, 'DELETE', '/api/puzzles/abc').length).toBe(0)
    expect(visible('panel-puzzle')).toBe(true)
  })

  it('deletes and goes back to the list', async () => {
    const { fetchMock } = await boot({
      'GET /api/today': [reply(MINE), reply({ day: '2026-12-14', stage: 'NONE' })],
      'DELETE /api/puzzles/abc': reply(null, { status: 204 }),
    })
    window.confirm = vi.fn(() => true)
    $('btn-delete').click()
    await flush()
    expect(calls(fetchMock, 'DELETE', '/api/puzzles/abc').length).toBe(1)
    expect(visible('panel-home')).toBe(true)
    expect(text('today-note')).toContain('isn’t painted yet')
  })

  it('takes one already gone as deleted', async () => {
    await boot({ 'GET /api/today': reply(MINE), 'DELETE /api/puzzles/abc': reply({}, { status: 404 }) })
    window.confirm = vi.fn(() => true)
    $('btn-delete').click()
    await flush()
    expect(visible('panel-home')).toBe(true)
  })

  it('says so when it can’t', async () => {
    await boot({ 'GET /api/today': reply(MINE), 'DELETE /api/puzzles/abc': reply({}, { status: 403 }) })
    window.confirm = vi.fn(() => true)
    $('btn-delete').click()
    await flush()
    expect(visible('panel-puzzle')).toBe(true)
    expect(text('error-box')).toBe('⚠ The puzzle couldn’t be deleted. Please try again.')
    await boot({ 'GET /api/today': reply(MINE), 'DELETE /api/puzzles/abc': new TypeError('down') })
    $('btn-delete').click()
    await flush()
    expect(text('error-box')).toBe('⚠ The puzzle couldn’t be deleted. Please try again.')
  })
})

describe('making a puzzle at home', () => {
  it('offers the form only at home', async () => {
    await boot()
    expect(visible('puzzle-form')).toBe(true)
    expect(document.querySelectorAll('#scenes .choice').length).toBe(2)
    expect(document.querySelector('#scenes .choice').textContent).toBe('🚜On the farm')
    expect(document.querySelectorAll('#levels .choice').length).toBe(3)
    expect($('title').maxLength).toBe(60)
    // The middle level is chosen to begin with; a scene is still needed.
    expect(document.querySelector('#levels .selected').dataset.id).toBe('medium')
    expect(text('level-hint')).toBe('Six differences.')
    expect($('btn-make').disabled).toBe(true)

    await boot({ 'GET /api/choices': reply({ ...CHOICES, make: false }) })
    expect(visible('puzzle-form')).toBe(false)
  })

  it('needs a scene and takes another level', async () => {
    await boot()
    $('scenes').click()
    expect($('btn-make').disabled).toBe(true)
    pick('scenes', 'sea')
    expect($('btn-make').disabled).toBe(false)
    expect(document.querySelector('#scenes .selected').dataset.id).toBe('sea')
    expect(document.querySelectorAll('#scenes .selected').length).toBe(1)
    $('levels').click()
    pick('levels', 'hard')
    expect(document.querySelectorAll('#levels .selected').length).toBe(1)
    expect(text('level-hint')).toBe('Eight differences.')
  })

  it('asks for the puzzle and follows it until it is done', async () => {
    vi.useFakeTimers()
    const { app, fetchMock } = await boot({
      'POST /api/puzzles': reply({ id: 'new' }, { status: 202 }),
      'GET /api/puzzles/new': [
        reply({ stage: 'WAITING', found: 0, wanted: 8, ahead: 2 }),
        reply({ stage: 'WAITING', found: 0, wanted: 8, ahead: 0 }),
        reply({ stage: 'PAINTING', found: 3, wanted: 8 }),
        reply({}, { status: 502 }),
        reply({ ...PUZZLE, id: 'new', day: '', title: 'Our sea', mine: true }),
      ],
    })
    pick('scenes', 'sea')
    pick('levels', 'hard')
    type('title', '  Our sea ')
    submit('puzzle-form')
    await flush()
    const sent = calls(fetchMock, 'POST', '/api/puzzles')[0][1]
    expect(sent.headers).toEqual({ 'Content-Type': 'application/json' })
    expect(JSON.parse(sent.body)).toEqual({ scene: 'sea', level: 'hard', title: 'Our sea' })
    expect(localStorage.getItem('spotdifference.pending')).toBe('new')
    expect(visible('panel-working')).toBe(true)
    expect(text('working-title')).toBe('Waiting for the painter… 2 ahead of you')
    expect(text('working-sub')).toContain('A few minutes')
    expect(text('elapsed')).toBe('0:00')

    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(text('working-title')).toBe('Painting your puzzle…')
    expect(text('elapsed')).toBe('0:03')
    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(text('working-sub')).toBe('3 of 8 differences so far. You can leave this page open.')
    // An answer that is no answer is waited out.
    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(visible('panel-working')).toBe(true)
    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(visible('panel-puzzle')).toBe(true)
    expect(text('puzzle-title')).toBe('Our sea')
    expect(text('puzzle-day')).toBe('Made at home · 2 differences')
    expect(localStorage.getItem('spotdifference.pending')).toBeNull()
    // The clock of the wait has stopped.
    await vi.advanceTimersByTimeAsync(5000)
    expect(text('elapsed')).toBe('0:12')
    expect(calls(fetchMock, 'GET', '/api/puzzles/new').length).toBe(5)
  })

  it('says why a puzzle wasn’t started', async () => {
    await boot({ 'POST /api/puzzles': reply({ error: 'Too many puzzles are waiting.' }, { status: 400 }) })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(text('error-box')).toBe('⚠ Too many puzzles are waiting.')
    expect(visible('panel-home')).toBe(true)
    expect($('btn-make').disabled).toBe(false)

    await boot({ 'POST /api/puzzles': reply(new Error('not json'), { status: 500 }) })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(text('error-box')).toBe('⚠ The puzzle couldn’t be started. Please try again.')

    await boot({ 'POST /api/puzzles': reply(null, { status: 500 }) })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(text('error-box')).toBe('⚠ The puzzle couldn’t be started. Please try again.')

    await boot({ 'POST /api/puzzles': new TypeError('down') })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(text('error-box')).toBe('⚠ Spot the Difference isn’t answering. Please try again in a minute.')
  })

  it('says so when the painting failed', async () => {
    vi.useFakeTimers()
    await boot({
      'POST /api/puzzles': reply({ id: 'new' }, { status: 202 }),
      'GET /api/puzzles/new': reply({ stage: 'FAILED', error: 'The painter didn’t change enough.' }),
    })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(visible('panel-home')).toBe(true)
    expect(text('error-box')).toBe('⚠ The painter didn’t change enough.')
    expect(localStorage.getItem('spotdifference.pending')).toBeNull()
    expect($('btn-make').disabled).toBe(false)
  })

  it('gives up after five answers in a row that are none', async () => {
    vi.useFakeTimers()
    const { app, fetchMock } = await boot({
      'POST /api/puzzles': reply({ id: 'new' }, { status: 202 }),
      'GET /api/puzzles/new': [reply({ stage: 'PAINTING', found: 0, wanted: 6 }), new TypeError('down'), reply({}, { status: 500 })],
    })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    for (let i = 0; i < 4; i++) await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(visible('panel-working')).toBe(true)
    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    expect(visible('panel-home')).toBe(true)
    expect(text('error-box')).toBe('⚠ Spot the Difference isn’t answering. Please try again in a minute.')
    expect(calls(fetchMock, 'GET', '/api/puzzles/new').length).toBe(6)
  })

  it('picks the wait up again after the page was closed', async () => {
    localStorage.setItem('spotdifference.pending', 'new')
    await boot({ 'GET /api/puzzles/new': reply({ ...PUZZLE, id: 'new', day: '' }) })
    expect(visible('panel-puzzle')).toBe(true)
    expect(localStorage.getItem('spotdifference.pending')).toBeNull()
  })

  it('stops following a puzzle when the list is opened meanwhile', async () => {
    vi.useFakeTimers()
    let answer
    const { app, fetchMock } = await boot({
      'POST /api/puzzles': reply({ id: 'new' }, { status: 202 }),
      'GET /api/puzzles/new': [
        reply({ stage: 'PAINTING', found: 0, wanted: 6 }),
        () => new Promise(resolve => { answer = resolve }),
      ],
    })
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    await vi.advanceTimersByTimeAsync(app.POLL_MS)
    // The second question is out; the list is opened before its answer comes.
    $('btn-more').click()
    await flush()
    expect(visible('panel-home')).toBe(true)
    answer(reply(PUZZLE))
    await flush()
    expect(visible('panel-home')).toBe(true)
    await vi.advanceTimersByTimeAsync(app.POLL_MS * 3)
    expect(calls(fetchMock, 'GET', '/api/puzzles/new').length).toBe(2)
  })

  it('works in a browser that keeps nothing', async () => {
    vi.useFakeTimers()
    const broken = () => { throw new Error('no storage') }
    vi.spyOn(localStorage, 'getItem').mockImplementation(broken)
    vi.spyOn(localStorage, 'setItem').mockImplementation(broken)
    vi.spyOn(localStorage, 'removeItem').mockImplementation(broken)
    await boot({
      'POST /api/puzzles': reply({ id: 'new' }, { status: 202 }),
      'GET /api/puzzles/new': reply({ ...PUZZLE, id: 'new', day: '' }),
    })
    expect(visible('panel-home')).toBe(true)
    pick('scenes', 'sea')
    submit('puzzle-form')
    await flush()
    expect(visible('panel-puzzle')).toBe(true)
  })
})

describe('when the app is down', () => {
  it('says so', async () => {
    await boot({ 'GET /api/choices': reply({}, { status: 503 }) })
    expect(text('error-box')).toBe('⚠ Spot the Difference isn’t answering. Please reload the page in a minute.')
    expect(visible('error-box')).toBe(true)
    await boot({ 'GET /api/choices': new TypeError('down') })
    expect(visible('error-box')).toBe(true)
  })
})
