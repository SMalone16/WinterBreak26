// Physics runs once per 50 ms Mineflayer step. Only the renderer interpolates.
// Units are blocks per step. Mineflayer yaw zero faces -Z, positive pitch is up.
const rad = Math.PI / 180
const limit = (v, lo, hi) => Math.max(lo, Math.min(hi, v))
const approach = (v, target, step) => v + limit(target - v, -step, step)
const angle = v => Math.atan2(Math.sin(v), Math.cos(v))
const keys = ['forward', 'back', 'left', 'right', 'sprint', 'jump', 'sneak']
const rotateSpeed = .85
const stallSpeed = .56

export function createMotion () {
  let kind, speed, heading, vertical, bank, pitch, turnRate, age, airStart, airborne
  let fast, wasW, wasS, wasJump, lastW, lastS, rollout, phase
  function reset () {
    kind = phase = ''
    speed = vertical = bank = pitch = turnRate = age = 0
    lastW = lastS = -100
    airborne = fast = wasW = wasS = wasJump = rollout = false
  }
  reset()

  function fly (me, input, turn) {
    const grounded = me.onGround || me.isInWater
    if (grounded && airborne) {
      rollout = true
      vertical = 0
    }
    airborne = !grounded
    if (speed < .3) rollout = false
    // The throttle adds energy along the runners. Braking in the air costs
    // airspeed and therefore lift. A dive can recover speed after a stall.
    const drag = grounded ? .024 : .009 + speed * speed * .003 + Math.abs(bank) * .007
    speed += (input.forward && !input.back ? .055 : 0) - drag
    if (input.back) speed -= grounded ? .095 : .027
    if (!grounded) speed -= vertical * .065
    speed = limit(speed, 0, me.isInWater ? .2 : 1.9)

    const yaw = me.yaw + turn * (grounded ? 3 : 3.8) * rad
    if (grounded && speed < .04) heading = yaw
    const error = angle(yaw - heading)
    const authority = limit(speed / rotateSpeed, 0, 1)
    bank += ((grounded ? 0 : limit(error * 2.6, -.65, .65) * authority) - bank) * .22
    const rate = grounded ? .078 * authority : .105 * Math.abs(bank) / Math.max(.8, speed)
    heading += limit(error, -rate, rate)
    const elevator = input.jump ? .38 : input.sneak ? -.34 : limit(me.pitch, -.52, .46)
    pitch = approach(pitch, elevator, .042)
    if (grounded && (speed < rotateSpeed || pitch < .09 || rollout)) {
      phase = rollout ? 'Rollout' : speed >= rotateSpeed ? 'Rotate' : 'Runway'
      // Maintain ground contact for the collision solver, even on level ice.
      vertical = -.08
    } else {
      const lift = limit((speed - stallSpeed) / (rotateSpeed - stallSpeed), 0, 1)
      const sink = .035 + .42 * (1 - lift) + .09 * bank * bank
      const target = speed * Math.sin(pitch) * (pitch > 0 ? lift : 1) - sink
      vertical += (target - vertical) * .25
      if (grounded) vertical = Math.max(.065, vertical)
      if (me.isCollidedVertically && !grounded && vertical > 0) vertical = 0
      vertical = limit(vertical, -.85, .78)
      if (me.position.y >= 123) vertical = Math.min(vertical, (125 - me.position.y) * .28)
      phase = speed < stallSpeed ? 'Stall' : vertical < -.08 ? 'Descent' : 'Flight'
    }
    return { yaw, y: vertical }
  }

  function skate (me, input, turn) {
    if (input.forward && !wasW) {
      fast = age - lastW <= 7
      lastW = age
    }
    if (input.back && !wasS) {
      if (age - lastS <= 7) speed = 0
      fast = false
      lastS = age
    }
    if (airborne && me.onGround) airborne = false
    let yaw = me.yaw, y = me.velocity.y
    if (airborne) {
      // Spins rotate the skater independently of the takeoff momentum.
      yaw += turn * 18 * rad
    } else {
      if (input.back) speed = Math.max(0, speed - .06)
      else if (input.forward) speed = approach(speed, fast ? .72 : .39, .033)
      else speed = Math.max(0, speed - .0025)
      turnRate += (turn * (6.4 - 1.8 * speed) * rad - turnRate) * .42
      yaw += turnRate
      // Carve toward the view with finite grip. Landing backwards and
      // flicking the mouse must never reverse the velocity in one step.
      const grip = .235 - .10 * speed
      heading += limit(angle(yaw - heading), -grip, grip)
      if (input.jump && !wasJump && me.onGround) {
        y = .55
        airborne = true
        turnRate = 0
        airStart = age
      }
    }
    wasW = input.forward
    wasS = input.back
    wasJump = input.jump
    return { yaw, y }
  }

  function step (me, input, mode, ice, down) {
    const skating = mode === 'WALK' && !me.isInWater &&
      (ice || (kind === 'ice' && airborne && !me.onGround && age - airStart < 45))
    const next = down ? 'down' : mode === 'FLY' ? 'flight' : skating ? 'ice' : ''
    if (!next) {
      if (kind) reset()
      return
    }
    if (next !== kind) {
      reset()
      kind = next
      const v = me.velocity
      speed = kind === 'ice' ? Math.min(.39, Math.hypot(v.x, v.z)) : 0
      heading = speed > .04 ? Math.atan2(-v.x, -v.z) : me.yaw
    }
    if (down) return { x: 0, y: Math.min(0, me.velocity.y), z: 0, yaw: me.yaw }
    age++
    if (me.isCollidedHorizontally) speed *= .36
    const turn = Number(input.left) - Number(input.right)
    const { yaw, y } = kind === 'flight' ? fly(me, input, turn) : skate(me, input, turn)
    return { x: -Math.sin(heading) * speed, y, z: -Math.cos(heading) * speed, yaw }
  }
  return {
    step, reset,
    get skating () { return kind === 'ice' },
    get speed () { return speed },
    get phase () { return phase },
    get heading () { return heading },
    get bank () { return bank },
    get pitch () { return airborne && kind === 'flight' ? Math.atan2(vertical, Math.max(.65, speed)) : 0 }
  }
}

// A short timeline of *resolved* poses. The simulation may deliver several
// catch-up steps together. Keep their spacing, absorb small timer jitter and
// never extrapolate into a wall or move the real collision box for a frame.
export function createTrack () {
  const history = []
  let lastTime = 0
  function push (me, motion, now, keyTurn) {
    const prev = history.at(-1)
    if (prev && (now - lastTime > 250 || prev.pos.distanceTo(me.position) > 4)) history.length = 0
    const time = history.length ? prev.time + 50 + limit(now - prev.time - 50, -2, 2) : now
    const turn = history.length ? prev.turn + (keyTurn ?? angle(me.yaw - prev.yaw)) : 0
    lastTime = now
    history.push({ time, turn, pos: me.position.clone(), yaw: me.yaw, heading: motion.heading,
      bank: motion.bank, pitch: motion.pitch })
    if (history.length > 7) history.shift()
  }
  function sample (me, now) {
    const last = history.at(-1)
    if (!last) return
    const t = now - 60
    let i = history.length - 1
    while (i > 0 && history[i - 1].time > t) i--
    const a = history[Math.max(0, i - 1)], b = history[i]
    const f = a === b ? 1 : limit((t - a.time) / (b.time - a.time), 0, 1)
    return {
      pos: a.pos.offset((b.pos.x - a.pos.x) * f, (b.pos.y - a.pos.y) * f, (b.pos.z - a.pos.z) * f),
      // Only smooth key turns. Mouse movement stays live across tick boundaries.
      yaw: me.yaw + (a.turn - last.turn) + (b.turn - a.turn) * f,
      heading: a.heading + angle(b.heading - a.heading) * f,
      bank: a.bank + (b.bank - a.bank) * f, pitch: a.pitch + (b.pitch - a.pitch) * f
    }
  }
  return { push, sample, clear () { history.length = 0 }, get active () { return !!history.length } }
}

const tracks = new WeakMap()
export const winterCameraActive = bot => !!tracks.get(bot)?.active

export function attachMotion (bot, read) {
  const motion = createMotion(), track = createTrack()
  tracks.set(bot, track)
  let saved, previousMode, keyTurn
  function restore () {
    if (!saved) return
    for (const k of keys) bot.spoofControlState(k, saved[k])
    saved = undefined
  }
  function reset () {
    restore()
    motion.reset()
    track.clear()
  }
  function before () {
    restore()
    const state = read(), me = bot.entity
    if (!state || !me || bot.vehicle || !bot.physicsEnabled || bot.isAlive === false) return reset()
    if (previousMode !== state.mode) reset()
    previousMode = state.mode
    const ice = state.mode === 'WALK' && bot.blockAt(me.position.offset(0, -.08, 0), false)?.name === 'packed_ice'
    const move = motion.step(me, bot.controlState, state.mode, ice, state.down)
    if (!move) return track.clear()
    keyTurn = angle(move.yaw - me.yaw)
    if (move.yaw !== me.yaw) void bot.look(move.yaw, me.pitch, true)
    me.velocity.set(move.x, move.y, move.z)
    saved = { ...bot.controlState }
    for (const k of keys) bot.spoofControlState(k, false)
    bot.jumpQueued = false
  }
  function after () {
    if (!saved) return
    restore()
    track.push(bot.entity, motion, bot.physics?.winterStepTime?.() ?? performance.now(), keyTurn)
  }
  bot.on('physicsTickBegin', before)
  bot.on('entityPhysicsTick', after)
  bot.on('forcedMove', reset)
  return {
    motion, track,
    dispose () {
      reset()
      tracks.delete(bot)
      bot.removeListener('physicsTickBegin', before)
      bot.removeListener('entityPhysicsTick', after)
      bot.removeListener('forcedMove', reset)
    }
  }
}
