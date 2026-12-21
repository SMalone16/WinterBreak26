// Velocities are blocks per 50 ms Mineflayer step. Yaw uses Mineflayer's
// convention (zero faces -Z). Only the normal physics engine moves the avatar.
const rad = Math.PI / 180
const limit = (v, lo, hi) => Math.max(lo, Math.min(hi, v))
const keys = ['forward', 'back', 'left', 'right', 'sprint', 'jump', 'sneak']

export function createMotion () {
  let kind, speed, heading, vertical, age, airStart, airborne, fast, wasW, wasS, wasJump, lastW, lastS
  function reset () {
    kind = ''
    speed = vertical = age = 0
    lastW = lastS = -100
    airborne = fast = wasW = wasS = wasJump = false
  }
  reset()
  function step (me, input, mode, ice, down) {
    const flight = mode === 'FLY'
    const skating = mode === 'WALK' && !me.isInWater &&
      (ice || (kind === 'ice' && airborne && !me.onGround && age - airStart < 45))
    const next = down ? 'down' : flight ? 'flight' : skating ? 'ice' : ''
    if (!next) {
      reset()
      return
    }
    if (next !== kind) {
      reset()
      kind = next
      heading = me.yaw
      speed = flight ? 0 : Math.min(.34, Math.hypot(me.velocity.x, me.velocity.z))
      vertical = flight ? .56 : 0
    }
    if (down) return { x: 0, y: Math.min(0, me.velocity.y), z: 0, yaw: me.yaw }
    let yaw = me.yaw, y = me.velocity.y
    const turn = Number(input.left) - Number(input.right)
    age++
    if (me.isCollidedHorizontally) speed *= .52
    if (flight) {
      // Turn the runners toward the aim gradually. Coasting retains both
      // momentum and a wider turn radius, even after a sudden camera turn.
      yaw += turn * 5 * rad
      const delta = Math.atan2(Math.sin(yaw - heading), Math.cos(yaw - heading))
      const rate = (input.forward ? 8 : 3.5) * rad
      heading += limit(delta, -rate, rate)
      if (input.back) speed = Math.max(0, speed - .19)
      else if (input.forward) speed = Math.min(1.9, speed + .115)
      else speed *= .986
      if (speed < .009) speed = 0
      const target = input.sneak ? -.78 : input.jump ? .85
        : age <= 5 ? .56 : limit(Math.sin(me.pitch) * speed, -.85, .85)
      vertical += (target - vertical) * .32
      if (me.position.y >= 124) vertical = Math.min(0, vertical)
      if (me.position.y <= 62) vertical = Math.max(.35, vertical)
      y = limit(vertical, 61 - me.position.y, 125 - me.position.y)
      y = limit(y, -.85, .85)
    } else {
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
      if (!airborne) {
        if (input.back) speed = Math.max(0, speed - .06)
        else if (input.forward) speed = Math.min(fast ? .72 : .39, speed + .035)
        else speed = Math.max(0, speed - .003)
        yaw += turn * 5 * rad
        heading = yaw
        if (input.jump && !wasJump && me.onGround) {
          y = .55
          airborne = true
          // Air timeout is relative to takeoff, independent of the tap clock.
          airStart = age
        }
      } else {
        yaw += turn * 18 * rad
      }
      wasW = input.forward
      wasS = input.back
      wasJump = input.jump
    }
    return { x: -Math.sin(heading) * speed, y, z: -Math.cos(heading) * speed, yaw }
  }
  return { step, reset, get skating () { return kind === 'ice' }, get speed () { return speed } }
}

// Mineflayer reads controls between physicsTickBegin and entityPhysicsTick,
// then sends player_input. Mask walking only for the collision simulation,
// restoring the real buttons before the packet is assembled.
export function attachMotion (bot, read) {
  const motion = createMotion()
  let saved
  function restore () {
    if (!saved) return
    for (const k of keys) bot.spoofControlState(k, saved[k])
    saved = undefined
  }
  function before () {
    restore()
    const state = read(), me = bot.entity
    if (!state || !me || bot.vehicle || !bot.physicsEnabled || bot.isAlive === false) {
      motion.reset()
      return
    }
    const ice = state.mode === 'WALK' && bot.blockAt(me.position.offset(0, -.08, 0), false)?.name === 'packed_ice'
    const move = motion.step(me, bot.controlState, state.mode, ice, state.down)
    if (!move) return
    if (move.yaw !== me.yaw) void bot.look(move.yaw, me.pitch, true)
    me.velocity.set(move.x, move.y, move.z)
    saved = { ...bot.controlState }
    for (const k of keys) bot.spoofControlState(k, false)
    bot.jumpQueued = false
  }
  function reset () {
    restore()
    motion.reset()
  }
  bot.on('physicsTickBegin', before)
  bot.on('entityPhysicsTick', restore)
  bot.on('forcedMove', reset)
  return {
    motion,
    dispose () {
      reset()
      bot.removeListener('physicsTickBegin', before)
      bot.removeListener('entityPhysicsTick', restore)
      bot.removeListener('forcedMove', reset)
    }
  }
}
