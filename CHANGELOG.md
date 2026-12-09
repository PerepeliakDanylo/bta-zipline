# BTA Zipline 2.1.0 — Changelog

For Better Than Adventure! 7.3_04 (Babric + HalpLibe). All changes since 2.0.0.
Worlds and configs from 2.0.0 keep working: existing item IDs are unchanged, new options are added with their defaults.

## New items
- Double Zipline Pulley — a pulley with two hooks: carry two items or two chests, or ride on one hook with cargo on the other. Recipe: 3 Iron Ingots over two Zipline Pulleys.
- Reinforced Double Zipline Pulley — unbreakable, +12% speed. Recipe: Double Pulley + 2 Steel + 2 Gold (like the Reinforced Pulley), or 2 Steel + Gold over two Reinforced Pulleys.
- Zipline Magnet — moves pulleys along a cable from a distance (see below). Recipe: Redstone, Iron and Gold in a horseshoe.
- Torch Bundle, Redstone Torch Bundle, Stick Bundle — 4 items in one (unpack back to 4); they hang neatly from cargo pulleys.

## Zipline Magnet
- Right-click switches Attract / Repel (the icon shows the mode; the switch sound stays centred).
- Aim at a pulley (up to 29 blocks) and use the pull key (default B, rebindable: "Magnet Pull / Repel Pulley").
- Tap: the pulley moves one place in its queue — toward you (Attract) or away from you (Repel), both pulleys roll to their new places. From the open end of the queue the next tap sends it along the cable to the other end; at the anchor end there is nowhere to go (a dull click). A tap on a pulley that is moving the wrong way turns it around.
- Hold: the pulley slides smoothly along the cable and never gets closer to an anchor than that anchor's first queue place. Let go inside a queue: it takes that place. Let go on the open cable: it keeps rolling to the queue at that end, or stays where it is (option "After Releasing Magnet": To Queue / Stay Here).
- Option "Pull Passing Trolleys": Pass Through (other pulleys swing aside while it passes) or Push Along (it pushes them; they return to their places afterwards).

## Cargo pulleys and queues
- Sneak + right-click an anchor with a pulley parks the new cargo pulley at the front of the queue; the others move back.
- Arriving pulleys slow down and park at the end of the queue — no more passing through parked pulleys or bouncing back. Option "Cargo Arrival at Queue": Join Queue / To Anchor.
- A parked pulley you ride to the far end parks first, next to the anchor (the queue makes room); get off inside the destination queue and it parks right there.
- Loading and unloading act on exactly the pulley you click (no more jumping to the last free pulley).
- Queues keep correct spacing: empty pulleys closer, loaded and double pulleys wider; stopped riders keep their place; queues settle again after the world is reloaded.
- Parked pulleys roll to their new places with a soft rolling sound.
- "Trolley Sidestep on Pass" (on by default): parked pulleys swing aside smoothly when a rider or cargo passes, then return under the cable.
- "Max Total Cargo Per Cable" (1–12, default 6) plus the real room on the cable (double and loaded pulleys need more): pulleys never overlap or stick out past the anchors.
- "Max Items Per Cargo Pulley" (1–64) and "Allow Stacked Cargo Items".
- Parked pulleys follow the cable at once when the tension (Cable Tensioner) or the Cable Sag option changes.
- Double pulley: the hook you aim at is the one you load, unload or punch. Two chests merge into one large 54-slot chest; Sneak + right-click with a chest keeps two separate 27-slot chests.
- Two identical slabs merge into a full double-slab block (right-click again to get both back).
- 3D firefly lanterns: Sneak + right-click a pulley with a firefly lantern hangs it upright under the hook, with fireflies around it (single player and servers). A normal right-click hangs it as a flat item.
- Cargo looks right: blocks hang flush under the crossbar; torches, levers and candles are clamped horizontally; tools, sticks and arrows hang level; rotatable blocks face you (4 directions); fences, gates, rails, ladders, slabs, buttons, trapdoors, stairs and Dragonfly models (e.g. Farlanders blocks) are aligned.
- Not mountable: loose layers (snow, leaves), powders, seeds, string and feathers.

## Riding
- "Ride Start": Auto-Start / Hold Still (wait for W or S).
- "At Cable End": Auto-Dismount / Stop at End (stop before the anchor: S turns around, Shift or Space gets off).
- "Dismounting While Stopped": Coast to End / Stay on Cable.
- "Rider Arrival at Queue": To Anchor / Stop at Queue.
- Shift within 2.6 blocks of an anchor puts you onto that anchor; Space always jumps off; Shift in the middle of the cable drops you below it.
- Looking back + W and pressing S both work when stopped at the end; no turning into the anchor.
- Smooth camera and rider movement (no more 20 Hz jitter).
- In Survival the pulley leaves your hand for the ride and returns to the same slot (it cannot be dropped mid-ride); with a full inventory it goes to an empty offhand slot before it is dropped.
- "Pulley Durability Wear" now really wears the pulley — faster at high speed, uphill and on taut cables. Reinforced pulleys never wear.
- "Accidental Derail Risk" (Off / Rare / Moderate / Risky) with "Drop Pulley on Derail" and "Cargo Can Derail". Reinforced pulleys never derail.
- "Tensioner Durability Wear" (128 uses).
- The Cable Tensioner also works with Cable Sag Off (it changes the speed only) and says so.

## Better With Hands
- A pulley in the prioritized offhand is used for riding, also with a torch in the main hand.
- First person: the empty hand is hidden while riding; option "Show Rider Hands on Pulley"; with both hands busy you sit on a seat (wooden swing, or a steel-and-gold gondola for reinforced pulleys).
- No pulley flicker when switching slots in Creative or swapping hands.

## Options menu
- Dependent options are greyed out and locked while their parent option is off (they keep their values).
- Reset restores the real defaults.
- Shorter button labels (English and Ukrainian).

## Multiplayer
- Pulleys and ride input are synced by their own network entries and packets — smooth on servers.
- Dedicated-server safe (no client code is loaded on the server).

## Fixes
- Lighting no longer flickers with F1 or when changing the held item; pulleys and anchors are lit smoothly at sunrise and sunset.
- The pulley is shown correctly in first person in Survival and Creative.
- Pulleys no longer drive into each other in queues, and the pulley you rode no longer rolls back into the queue when you get off.
- A queue that made room for a rider standing still on the cable closes up again as soon as the rider gets off or rides on.
- The magnet: no hand swing when right-clicking a pulley; a held pulley no longer creeps toward the anchor or makes its neighbour twitch; a pulley let go inside its own queue no longer rolls through the queue to the other anchor; on servers, one player letting go no longer disturbs pulleys another player is pushing.
- If the world is saved while a magnet holds a pulley, it takes its place in the queue after reloading.

## Localization
- Complete English and Ukrainian translations for all new items, options, messages and subtitles.
