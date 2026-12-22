import { lines } from './winterLines.mjs'

export const speaking = new WeakSet()
export const patterns = [
  ['Rocking horse', 'W  PR   S'],
  ['Toy train', 'R  WPS   '],
  ['Scarlet kite', ' R S W P ']
]
const paints = {
  W: ['White', '#fff7e6'], R: ['Red', '#e8494c'], P: ['Plank', '#bd8454'], S: ['Stick', '#e4c584']
}
function recipes (host) {
  const guide = document.createElement('div')
  guide.style.cssText = 'position:fixed;left:50%;transform:translateX(-50%);top:1%;display:flex;gap:1em;pointer-events:none;z-index:2147483646;text-align:center;color:#fff2cf;background:#0d322ef5;border:1px solid #eabb72;border-radius:8px;padding:.45em .8em;font:600 clamp(10px,1.55vh,14px)/1.25 system-ui'
  for (const [name, pattern] of patterns) {
    const card = document.createElement('div')
    card.textContent = name
    const grid = document.createElement('div')
    grid.style.cssText = 'display:grid;grid-template-columns:repeat(3,3.1em);gap:2px;margin-top:3px'
    for (const ch of pattern) {
      const cell = document.createElement('span')
      const [text, color] = paints[ch] ?? ['', '#ffffff18']
      cell.textContent = text
      cell.style.cssText = 'border-radius:2px;height:1.36em;color:' + (ch === 'R' ? '#fff' : '#201322') + ';background:' + color
      grid.append(cell)
    }
    card.append(grid)
    guide.append(card)
  }
  host.append(guide)
  return guide
}

// Only the winter session fetches this audio bank. Caption delivery never depends on audio permission.
export function startVoice (bot, options, win = window, bank = import('./winterAudio.mjs')) {
  const caption = document.createElement('div')
  caption.setAttribute('role', 'status')
  caption.style.cssText = 'display:none;position:fixed;bottom:23%;left:50%;transform:translateX(-50%);width:max-content;max-width:84%;pointer-events:none;border-left:4px solid #ffc557;background:#21181af2;color:#fff6dd;border-radius:4px;padding:9px 15px;z-index:2147483647;font:600 clamp(14px,1.45vw,21px)/1.45 system-ui;text-align:center'
  document.body.append(caption)
  let clips, current, timer, guide, serial = 0, disposed = false
  bank.then(m => { clips = m.default }).catch(() => {})
  function end () {
    serial++
    win.clearTimeout(timer)
    speaking.delete(bot)
    if (current) {
      current.onended = current.onerror = null
      current.pause()
      current = undefined
    }
    caption.style.display = 'none'
  }
  function say (key) {
    if (!Object.hasOwn(lines, key) || disposed) return
    end()
    const request = serial
    const warning = key === 'warn' || key === 'last'
    const text = lines[key]
    caption.textContent = 'Santa  •  ' + text
    caption.style.background = warning ? '#85162af5' : '#21181af2'
    caption.style.display = 'block'
    timer = win.setTimeout(end, Math.max(2800, text.length * 78))
    function play () {
      if (serial !== request || !clips?.[key] || !win.Audio || !options.volume) return
      try {
        const audio = current = new win.Audio('data:audio/mpeg;base64,' + clips[key])
        audio.volume = Math.min(1, options.volume / 100)
        audio.onended = () => { if (serial === request) end() }
        audio.onerror = () => { if (serial === request) speaking.delete(bot) }
        audio.play().then(() => {
          if (serial !== request) return
          speaking.add(bot)
          win.clearTimeout(timer)
          timer = win.setTimeout(end, 10000)
        }).catch(() => {})
      } catch { /* Subtitles remain visible if playback is blocked. */ }
    }
    if (clips) play()
    else bank.then(play).catch(() => {})
  }
  function update (task) {
    if (current) current.volume = Math.max(0, Math.min(1, options.volume / 100))
    const show = task.startsWith('Craft a twin set') && /crafting/.test(bot.currentWindow?.type ?? '')
    if (show && !guide) guide = recipes(document.body)
    if (!show && guide) { guide.remove(); guide = undefined }
  }
  return { say, update, dispose () { disposed = true; end(); caption.remove(); guide?.remove() } }
}
