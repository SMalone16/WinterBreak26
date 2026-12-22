# Lantern Hollow · Winter Break 2026

The town tree marks Lantern Square. Follow the market stalls to the frozen pond or take the candy-cane walk to the Merry Express. Listen for the workshop bell.

## Start a class

In the [TigerCraft Codespace](https://github.com/SMalone16/mc-web-client2026/tree/tigercraft), use the updated `tigercraft` branch and your usual session name. Winter 1.2.0 upgrades stock 1.0.0, 1.0.1 and 1.1.0 worlds in place. The protected square and cottage interiors update on chunk load. Old door orders retire, and completed deliveries still count. Stop Paper, pull the latest client, start the same session, then reload each browser.

```bash
SESSION=lantern bash startup.sh --lab 19
```

Alternatively select **19** alone in the picker. Wait for Paper to finish starting, then open the forwarded browser page on port 8080. Only the browser gateway should be forwarded. Enter `stop` in the Paper console to finish. Repeat the same session name to resume. Each session has its own inventory, terrain and list records. A new name starts a clean class. Existing worlds keep built terrain. New chunks outside town include ore veins. Use a fresh session if you want ores throughout the wilderness.

## Ride with Santa

1. **Ring the bell** under the striped awning near spawn. Keep four slots free for Santa’s kit. The arrow points toward your next stop. Ring again for lost pieces.
2. **Make a pair.** Open the crafting table to the left of the bell. Copy one of the three pictured patterns with one plank, one stick, red wool and white wool. Take the matching set of rocking horses, toy trains or kites from the output slot.
3. **Wrap and load.** At the loom, pick Peppermint Stripe, Holly & Gold or Midnight Snow. Use the barrel behind the sleigh to stow both presents. You can get back to building while another group is away.
4. **Stand on the gold** at the sleigh. The first load opens a 35-second boarding window for six riders. Step away to give up your seat. The passenger ride needs no commands. The team flies for 12 seconds per leg. Look around as you travel.
5. **Step off at each roof.** Find two lanterns around the chimney. Climb down between them. A present comes out of your sack on the way down. Use the yellow rug beside the tree to place it. Each player gets their own delivery credit. Use the cake table and hold use with the cookie and milk in turn for extra warmth.
6. **Climb back up** and stand on gold again. Santa waits up to 75 seconds at each of two cottages. Once everyone has delivered and climbed back aboard, the clock drops to 15 seconds. He calls at 15 and 5 seconds if you are off the sleigh. Stay behind and you can leave through the door and walk back. Your remaining gifts are saved. Use the barrel or stand on the square’s gold for another run. After two roofs the sleigh returns to the square. Step off and back on to ride again with any undelivered gifts.

The countdown runs on server ticks. Times assume 20 TPS. The route rotates through eight cottages. Deliveries unlock a star trail on personal flights. The naughty list still counts toward the Express penalty. Players can help with deliveries between penalties.

### Narration

Fourteen English voice clips ship with the browser. Master volume controls the voice. Music softens during speech. Captions work even when sound is muted or blocked. No voice API, microphone, or resource pack is needed. The default voice is synthesized with Flite RMS. To replace any line, put a matching WAV file such as `roof.wav` or `warn.wav` in a folder and run `node client/voices.mjs /path/to/takes` with FFmpeg, libflite and libmp3lame installed. Update `client/winterLines.mjs` to match the takes. Rebuild the client with the updated modules.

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
| Help Santa | Ring the bell at X −9, Z 25. Make a pair, wrap at the loom, load at X −3, Z 26 and stand on the gold. |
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
* The `winter*.mjs` modules under `client/` mirror TigerCraft’s `src/winter*.mjs`. Keep them in sync with the renderer, frame hook and loader in TigerCraft. Pin the rebuilt plugin after committing it.
* The three melodies and arrangements are original and royalty-free. Web Audio synthesizes every note locally, with no third-party recordings or streaming services.

### Multiplayer checks for a fresh world

1. Join from two browsers. Check first-join inventory and reconnect without another kit. Check personalized warmth bars and a full-hunger cocoa drink.
2. Check skating and a sideways landing from both cameras. Check the old holes are solid and no rod chest obstructs the ice. Mine 25 blocks outside town and check that no train penalty starts.
3. Check a delivery, a flight and a landing on a Chromebook. Check the Express from its platform and a forced rider disconnect/rejoin.
4. With seven loaded players on gold, check the six-seat limit. Step off and verify a waiting guest gets the seat. Stay behind on one roof to check warnings and recovery. Ride the full circuit with a second guest and check the return to the square.
5. Test a muted browser and an audible browser. Compare the caption to the spoken instruction and check for a single voice during last call. Run `node --test tigercraft/winter.test.mjs tigercraft/paper.test.mjs` in TigerCraft for the client checks.
