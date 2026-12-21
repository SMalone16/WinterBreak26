# Lantern Hollow · Winter Break 2026

The town tree marks Lantern Square. Follow the market stalls to the frozen pond or take the candy-cane walk to the Merry Express. Look up at midnight.

## Start a class

In the [TigerCraft Codespace](https://github.com/SMalone16/mc-web-client2026/tree/tigercraft), use the updated `tigercraft` branch and your usual session name. The 1.0.1 movement update can reuse a 1.0.0 Winter Break world. Stop Paper, pull the latest client, start the same session, then reload each browser.

```bash
SESSION=lantern bash startup.sh --lab 19
```

Alternatively select **19** alone in the picker. Wait for Paper to finish starting, then open the forwarded browser page on port 8080. Only the browser gateway should be forwarded. Enter `stop` in the Paper console to finish. Repeat the same session name to resume. Each session has its own inventory, terrain and list records. A new name starts a clean class.

## The village guide

| Activity | How to play |
| --- | --- |
| Get oriented | Use `/winter` for help and your conduct totals. Use `/village` to return home. You receive 16 snowballs on your first visit. |
| Skate | Step onto packed ice. W glides, double W accelerates, A and D steer, S brakes and double S stops. Double taps have a seven-tick window. |
| Jump | Tap Space and hold A or D to spin. Land within 30° of takeoff or its opposite. A wipeout costs two hearts. |
| Fish | Right-click the chest between the holes to borrow a rod. Cast into open water and reel in when the float dips. A jumping ribbon trout can knock you down. |
| Warm up | Right-click a villager or counter, select the treat and hold use. Gingerbread adds 25 warmth, potatoes 45, hot chocolate 60 and full health. Warmth normally drops one point every five seconds. At zero, you lose one heart every five seconds. |
| Fly | Use `/sleigh` or `/slay`. Look or use A/D to steer. W accelerates to 38 blocks per second at 20 TPS. Release W to coast, hold S to brake, Space to climb or Shift to descend. Repeat the command under open sky to land. |
| Help Santa | Find him while he is home. Right-click nearby or use `/work` on foot. Use the crafting table, then the loom. Right-click the cottage door matching the color in your HUD. Get a star cookie and a sparkling flight trail. |
| Midnight ride | At 11:24 PM game time Santa boards by the square for 30 real seconds at 20 TPS. Use `/board` within eight blocks of the sleigh. Six guests can ride and more can join in flight if a seat opens. Use `/board` again to leave. |
| Merry Express | Use `/board` near a carriage for a voluntary ride. Repeat to return to the square. The train is heated. |

### Two rules for mischief

Santa checks for **any** snowball hit on another player or **seven** successful block breaks. Both counts persist for the life of the session. Town buildings, the railway, the workshop and the reserved green depot are protected. Canceled breaks do not count.

The train uses a separate running score. Each hit adds four points and each break adds one. Every 20 points earns a three-minute ride. Change `train-threshold` in the plugin config to tune it. Countdown time uses online server ticks, so leaving pauses the ride. Completing a ride does not clear Santa’s list.

## Build and maintenance

The release JAR is under `dist/`. The launcher verifies its commit and SHA-256 and selects the generator before creating the world. Java 21, Paper 1.21.11 build 133, and the matching TigerCraft browser renderer are the target. The custom models, lights, signs, camera and wipeout poses require the integrated browser. A stock Java client alone will miss that layer.

Rebuild with a provisioned Paper session's libraries from this repository root.

```bash
bash build.sh /path/to/paper/libraries
```

This compiles and runs the pure Java tests before packaging. For the optional registry check, compile and run `test/Palette.java` with the patched Paper server JAR, libraries, Plan and Rules on the classpath. The test parses every distinct block state without starting a server.

* `Plan` lays out the village and reserves an empty protected green depot for a future Grinch quest. No Grinch encounter is active.
* `Valley` writes terrain and structures into chunk data. Use a fresh session to see new terrain revisions.
* `Rules` holds the skating, seating, conduct and route calculations. `Winter` handles Paper events, persistence and the outgoing channels. Browsers registering `pawling:glide` drive skating and flight locally through Mineflayer physics. Paper judges the actual takeoff and landing angles. Older browsers use `pawling:winter` with server velocity updates.
* `client/winter.mjs` and `client/winterMotion.mjs` mirror the TigerCraft modules under `src/`. The renderer uses the client's existing pose helpers. Keep them in sync when changing the protocol. Pin the rebuilt plugin after committing it.

### Multiplayer checks for a fresh world

1. Join from two browsers. Check first-join inventory and reconnect without another kit. Check personalized warmth bars and a full-hunger cocoa drink.
2. Check skating and a sideways landing from both cameras. Try both holes, a catch and a fish collision.
3. Check a delivery, a flight and a landing on a Chromebook. Check the Express from its platform and a forced rider disconnect/rejoin.
4. For the six-seat test, use seven eligible guests and one ineligible guest. In the server console, `time set 17400` opens boarding. Check departure at 18000 and return at 19800.
