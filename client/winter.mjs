import * as THREE from 'three'
import { Buffer } from 'buffer'
import { rig, targetPose } from './wrestlingPoses.mjs'

import { startWinterMusic } from './winterMusic.mjs'
import { startVoice } from './winterVoice.mjs'
import { attachMotion } from './winterMotion.mjs'

const rad = Math.PI / 180
const voiceChannel = 'pawling:santa'
const glide = 'pawling:runners'
const channel = 'pawling:winter'
const red = 0xd32036, cranberry = 0x881730, green = 0x11604b, gold = 0xffbe48
const white = 0xfff6df, dark = 0x251c2b, brown = 0x874736, tan = 0xd58a54
const bulbs = [0xff564d, 0xffdb71, 0x45ffc5, 0xff80b0, 0x89cdff]
const cube = new THREE.BoxGeometry().toNonIndexed()

// One opaque buffer per moving part. Local +Z points forward, in block units.
function batch (paint) {
  const pos = [], colors = []
  const { position, normal } = cube.attributes
  paint((x, y, z, w, h, d, hex) => {
    const c = new THREE.Color(hex)
    for (let i = 0; i < position.count; i++) {
      const k = .8 + .2 * normal.getY(i) - .16 * normal.getX(i) + .05 * normal.getZ(i)
      pos.push(x + position.getX(i) * w, y + position.getY(i) * h, z + position.getZ(i) * d)
      colors.push(k * c.r, k * c.g, k * c.b)
    }
  })
  const geo = new THREE.BufferGeometry()
  geo.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3))
  geo.setAttribute('color', new THREE.Float32BufferAttribute(colors, 3))
  geo.computeBoundingSphere()
  return new THREE.Mesh(geo, new THREE.MeshBasicMaterial({ vertexColors: true, toneMapped: false, fog: false }))
}

function santa (b, y, z) {
  const part = (x, h, d, w, a, l, c) => b(x, h + y, d + z, w, a, l, c)
  for (const k of [-1, 1]) {
    part(.18 * k, .27, 0, .3, .49, .35, red)
    part(.18 * k, .12, .07, .32, .24, .51, dark)
    part(.48 * k, .95, .03, .24, .56, .4, red)
    part(.48 * k, .67, .1, .26, .13, .4, white)
    part(.48 * k, .56, .13, .23, .18, .31, green)
  }
  part(0, .85, 0, .8, .83, .61, red)
  part(0, .49, 0, .83, .12, .65, white)
  part(0, .76, 0, .82, .13, .64, dark)
  part(0, .76, .34, .21, .16, .04, gold)
  part(0, .76, .37, .11, .07, .026, dark)
  part(0, 1.52, 0, .66, .61, .55, 0xffc094)
  part(0, 1.3, .3, .68, .27, .19, white)
  part(0, 1.08, .34, .42, .23, .18, white)
  part(0, 1.34, .403, .16, .05, .03, cranberry)
  part(0, 1.48, .336, .15, .13, .151, 0xff907e)
  for (const k of [-1, 1]) {
    part(.145 * k, 1.57, .29, .075, .082, .05, dark)
    part(.145 * k, 1.655, .29, .14, .04, .05, white)
    part(.319 * k, 1.49, 0, .081, .4, .59, white)
    part(.22 * k, 1.48, .29, .116, .06, .055, 0xff8272)
  }
  part(0, 1.78, 0, .78, .16, .69, white)
  part(0, 1.96, 0, .62, .21, .55, red)
  part(.12, 2.12, 0, .46, .13, .41, red)
  part(.38, 2.14, 0, .23, .23, .23, white)
}

function deer (b, x, z, leader) {
  const p = (dx, y, dz, w, h, d, c) => b(x + dx, y, z + dz, w, h, d, c)
  p(0, .98, 0, .62, .68, 1.21, brown)
  p(0, 1.37, .48, .47, .77, .46, tan)
  p(0, 1.51, .48, .5, .14, .5, green)
  p(0, 1.48, .78, .18, .18, .18, gold)
  p(0, 1.87, .69, .56, .51, .68, tan)
  p(0, 1.78, 1.09, .42, .28, .31, white)
  p(0, 1.89, 1.28, .21, .21, .16, leader ? 0xff1921 : dark)
  p(0, 1.12, -.66, .23, .3, .23, white)
  for (const k of [-1, 1]) {
    p(k * .185, 1.97, 1.04, .07, .1, .04, dark)
    p(k * .34, 2.12, .58, .23, .16, .11, brown)
    p(k * .21, 2.35, .51, .09, .62, .1, white)
    p(k * .39, 2.44, .51, .39, .09, .1, white)
    p(k * .55, 2.56, .51, .09, .27, .1, white)
    for (const end of [-1, 1]) {
      p(k * .2, .48, end * .45, .17, .53, .19, tan)
      p(k * .2, .19, end * .48, .18, .14, .24, dark)
    }
  }
}

function sled (b, royal) {
  const w = royal ? 2.85 : 1.5, d = royal ? 5.1 : 2.25
  b(0, .41, 0, w, .18, d, cranberry)
  b(0, .51, 0, w - .2, .06, d - .15, green)
  for (const k of [-1, 1]) {
    b(k * w * .36, .08, .1, .13, .13, d + .53, gold)
    b(k * w * .36, .3, d / 2 + .34, .13, .52, .16, gold)
    for (const end of [-1, 1]) b(k * w * .36, .25, end * d * .32, .15, .32, .13, brown)
    b(k * w * .48, .73, 0, .18, .54, d, red)
    b(k * w * .48, 1.03, 0, .21, .08, d, gold)
    b(k * w * .45, 1.09, -d * .4, .2, .49, d * .2, red)
    b(k * w * .45, 1.38, -d * .4, .22, .1, d * .21, gold)
    for (let j = -2; j <= 2; j++) b(k * w * .52, .74, j * d / 6, .1, .15, .15, white)
  }
  b(0, .92, -d / 2, w, .94, .16, red)
  b(0, 1.4, -d / 2, w, .1, .18, gold)
  b(0, .72, d / 2, w, .51, .16, red)
  if (royal) {
    // Gold floor trim identifies the walk-on area while docked.
    for (let i = -1; i <= 1; i++) b(i * .84, .56, 0, .65, .04, 2.9, gold)
    for (const k of [-1, 1]) b(.41 * k, .92, 6.6, .044, .045, 9, gold)
  } else {
    b(0, 1.07, -1.36, .65, .71, .58, green)
    b(0, 1.07, -1.36, .12, .73, .6, gold)
  }
}

function rail (b, engine) {
  b(0, .49, 0, 2.28, .23, 5.15, dark)
  b(0, .64, 0, 2.3, .11, 5, gold)
  for (const k of [-1, 1]) {
    for (const j of [-1.65, 0, 1.65]) {
      b(k * 1.01, .33, j, .27, .64, .65, red)
      b(k * 1.16, .33, j, .08, .26, .26, gold)
    }
    b(k * 1.09, .33, 0, .24, .1, 3.44, white)
    b(k * 1.08, .93, 0, .16, .51, 4.8, engine ? red : green)
    for (let j = -2; j <= (engine ? -1 : 2); j++) {
      b(k * 1.05, 1.91, j * 1.14, .12, 1.61, .12, red)
      b(k * 1.05, 2.46, j * 1.14 + .25, .22, .25, .22, gold)
    }
    for (let j = 0; j < 12; j++) b(k * 1.19, .98, j * .4 - 2.2, .1, .12, .12, bulbs[j % 5])
  }
  const z = engine ? -1.52 : 0, d = engine ? 2 : 5
  b(0, 2.77, z, 2.55, .21, d, red)
  b(0, 2.94, z, 2.43, .15, d - .1, white)
  if (engine) {
    b(0, 1.4, .89, 1.65, 1.27, 2.94, green)
    for (const i of [0, 1.6, 2.29]) b(0, 1.4, i, 1.7, 1.33, .12, gold)
    b(0, 2.45, 1.62, .48, .89, .5, dark)
    b(0, 2.95, 1.62, .83, .26, .84, red)
    b(0, 1.51, 2.41, .69, .71, .2, gold)
    b(0, 1.51, 2.53, .46, .46, .08, white)
    b(0, .65, 2.44, 2.38, .43, .24, red)
  }
}

function stringLights (b, h, phase) {
  if (!h) {
    for (let i = -9; i <= 9; i++) {
      const y = .62 - .55 * Math.cos(i * Math.PI / 9) ** 2
      if (phase === -1) b(i * .5, y, 0, .53, .075, .075, green)
      else if ((i + 10) % 2 === phase) b(i * .5, y - .12, 0, .19, .23, .2, bulbs[(i + 10) % 5])
    }
    return
  }
  for (let j = 2; j < h; j += 3) {
    const r = Math.floor((h - j + 2) / 3) + 1
    const count = 16 * r
    for (let i = 0; i < count; i++) {
      const a = Math.PI * 2 * i / count
      const y = j + .55 + .35 * Math.sin(4 * a)
      const scale = r + .65
      const x = Math.cos(a) * scale, z = Math.sin(a) * scale
      if (phase === -1) b(x, y, z, .16, .09, .16, green)
      else if (i % 4 === phase * 2) b(x, y - .12, z, .205, .255, .205, bulbs[(i / 2 + j) % 5])
    }
  }
}

function snowfolk (b, bonnet) {
  const wool = bonnet ? red : 0x15859e
  b(0, 2, 0, 1.12, .22, 1.12, wool)
  b(.29, 1.67, .55, .25, .54, .13, wool)
  b(.29, 1.46, .55, .26, .09, .14, gold)
  b(0, 2.5, .69, .16, .15, .41, 0xff812c)
  for (const k of [-1, 1]) {
    b(k * .21, 2.68, .517, .09, .11, .06, dark)
    b(k * .21, 2.36, .517, .08, .08, .06, dark)
    b(k * .36, 2.46, .517, .12, .07, .05, 0xff9784)
    b(k * .84, 1.61, 0, .71, .1, .12, brown)
    b(k * 1.11, 1.77, 0, .12, .34, .12, brown)
  }
  for (let j = -1; j <= 1; j++) {
    b(.11 * j, 2.29, .517, .07, .07, .06, dark)
    b(0, 1.13 + .36 * j, .517, .11, .11, .08, dark)
  }
  b(0, 3.04, 0, 1.27, .15, 1.27, bonnet ? white : dark)
  b(0, 3.34, 0, .88, .51, .88, bonnet ? red : dark)
  b(0, 3.21, 0, .91, .14, .91, bonnet ? green : cranberry)
  if (bonnet) b(.14, 3.71, 0, .29, .27, .29, white)
}

const signs = { Workshop: 'SANTA’S TOY SHOP', Cocoa: 'HOT CHOCOLATE', Bakery: 'GINGERBREAD', Hearth: 'HOT POTATOES', Station: 'MERRY EXPRESS' }
function sign (kind) {
  const canvas = document.createElement('canvas')
  canvas.width = 512
  canvas.height = 104
  const c = canvas.getContext('2d')
  c.fillStyle = kind === 'Cocoa' ? '#811f35' : '#123d35'
  c.fillRect(0, 0, 512, 104)
  c.strokeStyle = '#efbe66'
  c.lineWidth = 4
  c.strokeRect(6, 6, 500, 92)
  c.textAlign = 'center'
  c.font = 'bold 44px Georgia,serif'
  c.fillStyle = '#fff3cf'
  c.fillText(signs[kind], 256, 67, 444)
  const map = new THREE.CanvasTexture(canvas)
  map.colorSpace = THREE.SRGBColorSpace
  return new THREE.Mesh(new THREE.PlaneGeometry(4.6, .93), new THREE.MeshBasicMaterial({ map, toneMapped: false }))
}

export function model (kind) {
  const group = new THREE.Group()
  const add = (draw, tag = '') => {
    const mesh = batch(draw)
    mesh.name = tag
    group.add(mesh)
  }
  if (Object.hasOwn(signs, kind)) group.add(sign(kind))
  else if (kind === 'bonnet' || kind === 'tophat') add(b => snowfolk(b, kind === 'bonnet'))
  else if (kind === 'santa') add(b => santa(b, 0, 0))
  else if (kind === 'elf') add(b => santa((x,y,z,w,h,d,c) => b(x*.8,y*.8,z*.8,w*.8,h*.8,d*.8,c===red?green:c), 0, 0))
  else if (kind.startsWith('treats')) add(b => {
    if (kind !== 'treats1') {
      b(-.14,.02,0,.41,.04,.38,white)
      for (const k of [-1, 1]) {
        b(-.14,.08,k*.08,.23,.07,.14,tan)
        b(-.19,.12,k*.08,.04,.025,.04,dark)
        b(-.1,.12,k*.1,.05,.025,.05,brown)
      }
    }
    if (kind !== 'treats2') {
      b(.2,.15,0,.2,.3,.2,0xb3e4f6)
      b(.2,.28,0,.21,.04,.21,white)
      b(.24,.37,.03,.035,.16,.035,red)
    }
  })
  else if (kind.startsWith('parcel')) add(b => {
    const paper = [red, green, 0x4a8be1][+kind.at(-1)]
    const ribbon = kind === 'parcel1' ? gold : white
    b(0,.32,0,.78,.62,.78,paper)
    b(0,.59,0,.84,.12,.84,paper)
    b(0,.34,0,.14,.67,.85,ribbon)
    b(0,.34,0,.85,.67,.14,ribbon)
    for (const k of [-1,1]) {
      b(k*.13,.74,0,.18,.12,.14,ribbon)
      b(k*.2,.78,0,.07,.13,.14,ribbon)
    }
  })
  else if (kind === 'north') {
    add(b => sled(b, true))
    add(b => santa(b, .53, 1.81), 'driver')
    for (let i = 0; i < 5; i++) {
      add(b => {
        if (i === 4) deer(b, 0, 0, true)
        else for (const k of [-1, 1]) deer(b, k * .83, 0, false)
      }, 'team')
      group.children.at(-1).position.z = 4.4 + 2.24 * i
    }
  } else if (kind === 'fly') add(b => sled(b, false))
  else if (kind === 'engine' || kind === 'coach') add(b => rail(b, kind === 'engine'))
  else if (kind === 'eave' || /^fir([6-9]|1[0-5])$/.test(kind)) {
    for (let i = -1; i < 2; i++) add(b => stringLights(b, Number(kind.slice(3)) || 0, i), 'wire' + i)
  } else throw Error('Unknown winter model')
  return group
}

export function decode (data) {
  const [header, ...lines] = Buffer.from(data).toString().split('\n')
  if (lines.length > 90) return
  const [mode, yaw, seconds, heat, hits, blocks, ...task] = header.split(' ')
  const lights = mode === 'lights'
  if (!lights && (!['WALK', 'TRAIN', 'FLY', 'SANTA'].includes(mode) ||
    ![seconds, heat, hits, blocks, yaw === '-' ? 0 : yaw].every(x => Number.isFinite(+x)))) return
  const rows = []
  for (const line of lines) {
    const [id, ...values] = line.split(' ')
    if (values.length !== 4 || !values.every(x => Number.isFinite(+x) && Math.abs(+x) <= 1e9)) continue
    const [x, y, z, angle] = values.map(v => +v / 100)
    if (!(lights ? /^(fir([6-9]|1[0-5])|eave|bonnet|tophat|Cocoa|Bakery|Hearth|Station|Workshop)$/ : /^(rail[0-5]|north|santa|elf|target|seat|treats[0-2]|parcel[0-2]|(fall|fly)\d+)$/).test(id)) continue
    const kind = id.startsWith('rail') ? (id === 'rail0' ? 'engine' : 'coach') : id.replace(/^fly\d+$/, 'fly')
    rows.push({ key: lights || id.startsWith('parcel') || id.startsWith('treats') ? [id, x, z].join(':') : id, kind, x, y, z, angle })
  }
  return { lights, rows, mode, yaw, seconds: +seconds, heat: +heat, hits: +hits, blocks: +blocks, task: task.join(' ') }
}

export function bearing (pos, yaw, target) {
  if (!target) return ''
  const dx = target.x - pos.x, dz = target.z - pos.z
  const distance = Math.hypot(dx, dz)
  if (distance < 1.2) return ''
  const octant = Math.round((Math.atan2(dx, -dz) + yaw) * 4 / Math.PI)
  return ['↑','↗','→','↘','↓','↙','←','↖'][(octant % 8 + 8) % 8] + ' ' + Math.round(distance) + 'm   •   '
}

// The pinned protocol writer adds an absolute C-string end offset twice
// for a third entry. Paper accumulates registrations across packets.
export function registerWinterChannels (client, motion) {
  const names = motion ? [channel, glide, voiceChannel] : [channel, voiceChannel]
  for (const name of names) client.writeChannel?.('minecraft:register', [name])
}

export function attachWinter (bot, viewer, getWorld, frames, options) {
  const client = bot._client
  const cache = new Map(), objects = new Map(), falls = new Map()
  let voice, world, status, details, panel, last, stopMusic, previous = 0, perspective, driver
  let entities, original, restore = []
  function clearPoses () {
    for (const undo of restore) undo()
    restore = []
  }
  function render (...args) {
    clearPoses()
    original.apply(this, args)
    for (const [id, remaining] of falls) {
      const entity = id === bot.entity?.id ? this.playerEntity : this.entities[id]
      if (!entity?.playerObject || !entity.visible) continue
      const a = Math.min(1, (31 - remaining) / 7, remaining / 7)
      const p = targetPose([id, 'FLAT', 0, 0, 0, 0, 1])
      p.lean = a * Math.PI * .49
      p.center = .79 - a * .52
      p.twist = Math.sin((30 - remaining) / 30 * Math.PI) * .5
      p.arm = 1.9 * a
      restore.push(rig(entity.playerObject, p))
    }
  }
  function unhook () {
    clearPoses()
    if (entities && entities.render === render) entities.render = original
    entities = undefined
    for (const obj of objects.values()) world.sceneOrigin.removeAndUntrack(obj.root)
    objects.clear()
  }
  function sync (data) {
    if (!world?.sceneOrigin || !data) return
    const seen = new Set()
    for (const row of data.rows) {
      if (row.key === 'target' || row.key === 'seat' || row.key.startsWith('fall')) continue
      seen.add(row.key)
      let obj = objects.get(row.key)
      if (!obj) {
        if (!cache.has(row.kind)) cache.set(row.kind, model(row.kind))
        const root = cache.get(row.kind).clone()
        world.sceneOrigin.addAndTrack(root)
        obj = { root, static: data.lights, x: row.x, y: row.y, z: row.z, yaw: -row.angle * rad }
        objects.set(row.key, obj)
      }
      obj.target = row
      if (data.lights) {
        obj.root.position.set(row.x, row.y, row.z)
        obj.root.rotation.y = -row.angle * rad
      }
    }
    for (const [key, obj] of objects) {
      if (obj.static !== data.lights || seen.has(key)) continue
      world.sceneOrigin.removeAndUntrack(obj.root)
      objects.delete(key)
    }
  }
  function camera (take) {
    const state = viewer.playerState?.reactive
    if (!state) return
    if (take && perspective == null) {
      perspective = state.perspective
      state.perspective = 'third_person_back'
    } else if (!take && perspective != null) {
      state.perspective = perspective
      perspective = undefined
    }
  }
  function stop () {
    driver?.dispose()
    driver = undefined
    voice?.dispose()
    voice = undefined
    stopMusic?.()
    stopMusic = undefined
    const index = frames.indexOf(frame)
    if (index >= 0) frames.splice(index, 1)
    camera(false)
    unhook()
    falls.clear()
    for (const group of cache.values()) for (const mesh of group.children) {
      mesh.geometry.dispose()
      mesh.material.map?.dispose()
      mesh.material.dispose()
    }
    cache.clear()
    panel?.remove()
    panel = world = details = status = undefined
  }
  function frame () {
    if (driver?.track.active) bot.physics?.flushWinterFrame?.()
    const now = performance.now()
    if (now - last > 5000) return stop()
    if (!status || !bot.entity) return
    const next = getWorld()
    if (world !== next || entities !== next?.entities) {
      unhook()
      world = next
      if (world?.entities?.render) {
        entities = world.entities
        original = entities.render
        entities.render = render
      }
      sync(details)
      sync(status)
    }
    const alpha = 1 - Math.exp(-Math.max(1, now - previous) / 54)
    previous = now
    const me = bot.entity
    camera(status.mode === 'FLY' || falls.has(me.id))
    voice?.update(status.task)
    const pose = driver?.track.sample(me, now)
    const pos = pose?.pos ?? me.position
    if (pose) {
      viewer.backend?.updateCamera(pos, pose.yaw, me.pitch, { instant: true })
    }
    let hint = 'Lantern Hollow   •   /winter   •   /sleigh'
    const wave = .82 + .18 * Math.cos(now / 420)
    for (const [key, obj] of objects) {
      const { target: t, root } = obj
      if (obj.static) {
        if (root.children.length !== 3) continue
        root.children[1].material.color.setScalar(wave)
        root.children[2].material.color.setScalar(1.64 - wave)
        continue
      }
      const distance = Math.hypot(t.x - pos.x, t.y - pos.y, t.z - pos.z)
      if (key.startsWith('rail') && distance < 7) hint = '/board   •   Merry Express'
      const mine = key === 'fly' + me.id
      if (mine) {
        root.position.set(pos.x, pos.y, pos.z)
        root.rotation.set(-(pose?.pitch ?? 0), (pose?.heading ?? me.yaw) - Math.PI, pose?.bank ?? 0, 'YXZ')
        continue
      }
      const a = distance > 100 || Math.hypot(t.x - obj.x, t.y - obj.y, t.z - obj.z) > 5 ? 1 : alpha
      obj.x += (t.x - obj.x) * a
      obj.y += (t.y - obj.y) * a
      obj.z += (t.z - obj.z) * a
      const delta = -t.angle * rad - obj.yaw
      obj.yaw += Math.atan2(Math.sin(delta), Math.cos(delta)) * a
      root.position.set(obj.x, obj.y, obj.z)
      root.rotation.y = obj.yaw
      if (key === 'north') {
        root.children[1].visible = !objects.has('santa')
        // Sample the rider and sleigh together so the camera never bounces between packets.
        if (status.mode === 'SANTA') {
          const seat = status.rows.find(row => row.key === 'seat')
          if (seat) {
            const focus = pos.clone().set(obj.x + seat.x - t.x, obj.y + seat.y - t.y, obj.z + seat.z - t.z)
            viewer.backend?.updateCamera(focus, me.yaw, me.pitch, { instant: true })
          }
        }
      }
      if (key === 'north') for (let i = 2; i < root.children.length; i++) {
        root.children[i].position.y = .13 * Math.sin(now / 130 + i * 1.3)
        root.children[i].rotation.x = .09 * Math.cos(now / 140 + i)
      }
    }
    if (driver?.motion.skating || status.yaw !== '-') hint = 'W glide ×2 boost   •   S brake ×2 stop   •   A/D turn   •   Space jump'
    if (status.mode === 'FLY') {
      const m = driver?.motion
      const phase = !m?.phase || (m.phase === 'Runway' && !m.speed) ? 'Parked' : m.phase
      const advice = {
        Parked: 'W to roll • /sleigh to exit',
        Runway: 'W accelerate • At 17 b/s pull up with Space',
        Rotate: 'Space to lift off • A/D steer',
        Flight: 'A/D bank • Aim up/down • S slow • Shift descend',
        Descent: 'Ease nose up to flare • S brake after touchdown',
        Stall: 'Nose down and W to regain speed',
        Rollout: 'Hold S to stop • /sleigh to exit'
      }
      hint = phase + '   •   ' + Math.round((m?.speed ?? 0) * 20) + ' b/s   •   ' + advice[phase]
    }
    if (status.mode === 'TRAIN') hint = status.seconds ? 'Merry Express   •   ' + status.seconds + 's remaining' : 'Merry Express   •   /board to leave'
    if (status.mode === 'SANTA' || (status.mode === 'WALK' && !driver?.motion.skating && !hint.includes('Express'))) hint = status.task
    if (status.mode === 'WALK' && hint === status.task) hint = bearing(pos, me.yaw, status.rows.find(r => r.key === 'target')) + hint
    if (falls.has(me.id)) hint = 'Wipeout!   −2 ♥'
    if (panel.textContent !== hint) panel.textContent = hint
  }
  client.once('login', () => {
    registerWinterChannels(client, typeof bot.spoofControlState === 'function')
  })
  client.once('end', stop)
  client.on('custom_payload', packet => {
    if (packet.channel === voiceChannel && packet.data?.length <= 24) {
      voice?.say(Buffer.from(packet.data).toString())
      return
    }
    if ((packet.channel !== channel && packet.channel !== glide) || !packet.data || packet.data.length > 16384) return
    const data = decode(packet.data)
    if (!data) return
    last = performance.now()
    if (data.lights) details = data
    else {
      status = data
      falls.clear()
      for (const { key, angle } of data.rows) if (key.startsWith('fall')) falls.set(+key.slice(4), angle)
      if (packet.channel === glide) {
        driver ??= attachMotion(bot, () => status && { mode: status.mode, down: falls.has(bot.entity?.id) })
      }
    }
    sync(data)
    if (panel) return
    panel = document.createElement('div')
    panel.style.cssText = 'position:fixed;bottom:16%;left:50%;transform:translateX(-50%);width:max-content;max-width:90%;text-align:center;padding:6px 14px;border:1px solid #f6ce82;border-radius:6px;color:#fff1d3;background:#123731e0;pointer-events:none;z-index:25;font:600 clamp(11px,1.15vw,15px)/1.5 system-ui'
    document.body.append(panel)
    voice = startVoice(bot, options)
    stopMusic = startWinterMusic(bot, options)
    frames.push(frame)
  })
}
