# Lantern Hollow · Winter Break 2026

The town tree marks Lantern Square. Follow the market stalls to the frozen pond or take the candy-cane walk to the Merry Express. Look up at midnight.

## Start a class

In the [TigerCraft Codespace](https://github.com/SMalone16/mc-web-client2026/tree/tigercraft), use the updated `tigercraft` branch and your usual session name. Winter 1.1.0 can reuse a 1.0.0 or 1.0.1 Winter Break world. Stop Paper, pull the latest client, start the same session, then reload each browser.

```bash
SESSION=lantern bash startup.sh --lab 19
```

Alternatively select **19** alone in the picker. Wait for Paper to finish starting, then open the forwarded browser page on port 8080. Only the browser gateway should be forwarded. Enter `stop` in the Paper console to finish. Repeat the same session name to resume. Each session has its own inventory, terrain and list records. A new name starts a clean class. Existing worlds keep built terrain. New chunks outside town include ore veins. Use a fresh session if you want ores throughout the wilderness.

## The village guide

| Activity | How to play |
| --- | --- |
| Get oriented | Use `/winter` for help and your conduct totals. Use `/village` to return home. You receive 16 snowballs on your first visit. |
| Skate | Step onto packed ice. W glides, double W accelerates, A and D steer, S brakes and double S stops. Double taps have a seven-tick window. |
| Jump | Tap Space and hold A or D to spin. Land within 30° of takeoff or its opposite. A wipeout costs two hearts. |
| Explore | Once either X or Z is beyond ±57, walk, mine, craft, build and fight mobs. Santa’s workshop and the green depot remain protected. Hunger and fall damage apply in the wilderness. Your inventory stays with you on death. |
| Music | Three original bell jingles play during the event. Use the music switch, Music Volume and master volume in Settings. Click or press a key if the browser is waiting for input. |
| Warm up | Right-click a villager or counter, select the treat and hold use. Gingerbread adds 25 warmth, potatoes 45, hot chocolate 60 and full health. Warmth normally drops one point every five seconds. At zero, you lose one heart every five seconds. |
| Take off | On foot, face east or west from one end of the rink. Use `/sleigh` or `/slay`. Leave at least 16 clear blocks ahead. Hold W, then pull up with Space at 17 blocks per second. |
| Fly | Look to steer and pitch, or use A/D to bank, Space to pitch up and Shift to pitch down. W adds power and S slows you down. If you stall, point down and hold W to recover. |
| Land | Line up with the long axis of the rink. Ease off W, aim slightly down and gently raise the nose before contact. Hold S on the ground. Repeat either command when stopped to step out. |
| Help Santa | Find him while he is home. Right-click nearby or use `/work` on foot. Use the crafting table, then the loom. Right-click the cottage door matching the color in your HUD. Get a star cookie and a sparkling flight trail. |
| Midnight ride | At 11:24 PM game time Santa boards by the square for 30 real seconds at 20 TPS. Use `/board` within eight blocks of the sleigh. Six guests can ride and more can join in flight if a seat opens. Use `/board` again to leave. |
| Merry Express | Use `/board` near a carriage for a voluntary ride. Repeat to return to the square. The train is heated. |

### Town rules

The square inside and around the railway, Santa’s workshop and the green depot are protected. Mining and building elsewhere are penalty-free. The rink is continuous packed ice. The old fishing activity is retired, and existing worlds close the fishing holes and remove the empty rod chest as those chunks load.

A snowball hit on another player puts you on Santa’s naughty list for the session. Each hit adds four points. Every 20 points earns a three-minute ride on the Merry Express. Change `train-threshold` to tune it. Leaving pauses the countdown. Completing a ride does not clear Santa’s list.

## Build and maintenance

The release JAR is under `dist/`. The launcher verifies its commit and SHA-256 and selects the generator before creating the world. Java 21, Paper 1.21.11 build 133, and the matching TigerCraft browser renderer are the target. The custom models, lights, signs, camera and wipeout poses require the integrated browser. A stock Java client alone will miss that layer.

Rebuild with a provisioned Paper session's libraries from this repository root.

```bash
bash build.sh /path/to/paper/libraries
```

This compiles and runs the pure Java tests before packaging. For the optional registry check, compile and run `test/Palette.java` with the patched Paper server JAR, libraries, Plan and Rules on the classpath. The test parses every distinct block state without starting a server.

* `Plan` lays out the village and reserves an empty protected green depot for a future Grinch quest. No Grinch encounter is active.
* `Valley` writes terrain and structures into chunk data. Use a fresh session to see new terrain revisions.
* `Rules` checks landings, parking, seating, conduct and routes. `Winter` handles Paper events, persistence and outgoing channels. The integrated browser advertises `pawling:runners`. Older browsers can read `pawling:winter` snapshots and must reload to use the sleigh.
* Mineflayer resolves collisions at 20 steps per second. During skating and flight, a render hook services any due steps through the same physics clock. The camera and local sleigh share a 60 ms interpolation buffer. Mouse input stays live. Paper judges skate landings and checks for a stopped, grounded sleigh before dismount.
* The three modules under `client/` mirror TigerCraft’s `src/winter*.mjs`. Keep them in sync with the renderer, frame hook and loader in TigerCraft. Pin the rebuilt plugin after committing it.
* The three melodies and arrangements are original and royalty-free. Web Audio synthesizes every note locally, with no third-party recordings or streaming services.

### Multiplayer checks for a fresh world

1. Join from two browsers. Check first-join inventory and reconnect without another kit. Check personalized warmth bars and a full-hunger cocoa drink.
2. Check skating and a sideways landing from both cameras. Check the old holes are solid and no rod chest obstructs the ice. Mine 25 blocks outside town and check that no train penalty starts.
3. Check a delivery, a flight and a landing on a Chromebook. Check the Express from its platform and a forced rider disconnect/rejoin.
4. For the six-seat test, use seven eligible guests and one ineligible guest. In the server console, `time set 17400` opens boarding. Check departure at 18000 and return at 19800.
