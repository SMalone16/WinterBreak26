import { speaking } from './winterVoice.mjs'
// Original eight-bar winter miniatures, synthesized locally. Each pair of
// digits is two eighth notes in the major scale. A dash lets the bell ring.
const songs = [
  { bpm: 112, root: 72, bass: '16425151', bars: [
    '3-335-31', '6-65 3---', '4-46 8-64', '2-32 1-2-',
    '5-55 7-65', '8-75 3-1-', '2-45 7-62', '3-21 1---'
  ] },
  { bpm: 94, root: 67, bass: '14362511', bars: [
    '5--- 3-12', '4-65 4---', '3-57 5-32', '1-36 8---',
    '6-42 4-6-', '7-65 2-7-', '8-53 1-23', '5-32 1---'
  ] },
  { bpm: 122, root: 70, bass: '15641551', bars: [
    '1-35 8-83', '2-57 5-52', '3-68 6-53', '4-46 5-4-',
    '3-35 8-65', '7-52 7-52', '5-42 3-2-', '1-35 1---'
  ] }
]
const scale = [0, 2, 4, 5, 7, 9, 11, 12]
const active = new WeakSet()
export const winterMusicActive = bot => active.has(bot)

export function startWinterMusic (bot, options, win = window) {
  if (!win.AudioContext) return () => {}
  let ctx, master, next, tune = 0, step = 0, volume
  function note (midi, at, length, level, type = 'sine') {
    const osc = ctx.createOscillator(), gain = ctx.createGain()
    osc.type = type
    osc.frequency.value = 440 * 2 ** ((midi - 69) / 12)
    gain.gain.setValueAtTime(0, at)
    gain.gain.linearRampToValueAtTime(level, at + .012)
    gain.gain.exponentialRampToValueAtTime(.0001, at + length)
    osc.connect(gain).connect(master)
    osc.start(at)
    osc.stop(at + length)
  }
  function play () {
    if (!ctx || ctx.state !== 'running') return
    const target = options.enableMusic ? options.volume * options.musicVolume / 10000 * (speaking.has(bot) ? .18 : 1) : 0
    if (target !== volume) {
      volume = target
      master.gain.setTargetAtTime(volume, ctx.currentTime, .025)
    }
    // Schedule against audio time, independently of render stalls and TPS.
    next = Math.max(next, ctx.currentTime + .015)
    while (next < ctx.currentTime + .32) {
      const song = songs[tune], bar = Math.floor(step / 8), beat = step % 8
      const eighth = 30 / song.bpm
      const degree = song.bars[bar].replace(' ', '')[beat]
      if (volume && degree !== '-') {
        const midi = song.root + scale[+degree - 1]
        note(midi, next, .94, .14)
        note(midi + 12, next, .39, .038)
        note(midi + 28, next, .14, .012)
      }
      if (volume && beat % 2 === 0) {
        const bass = song.root - 24 + scale[+song.bass[bar] - 1]
        note(bass + [0, 7, 12, 7][beat / 2], next, eighth * 4, .095, 'triangle')
      }
      next += eighth
      if (++step === 64) {
        step = 0
        tune = (tune + 1) % songs.length
        next += 2.5
      }
    }
  }
  function unlock () {
    try {
      if (!ctx) {
        ctx = new win.AudioContext()
        master = ctx.createGain()
        master.gain.value = 0
        master.connect(ctx.destination)
        next = ctx.currentTime + .03
      }
      if (ctx.state === 'suspended') void ctx.resume().catch(() => {})
    } catch { /* A blocked audio device must not interrupt movement. */ }
  }
  active.add(bot)
  unlock()
  const timer = win.setInterval(play, 100)
  win.addEventListener('pointerdown', unlock)
  win.addEventListener('keydown', unlock)
  return () => {
    active.delete(bot)
    win.removeEventListener('pointerdown', unlock)
    win.removeEventListener('keydown', unlock)
    win.clearInterval(timer)
    if (ctx) void ctx.close().catch(() => {})
  }
}
