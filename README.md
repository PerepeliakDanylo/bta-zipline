# BTA Zipline

Adds **6-directional Zipline Anchors**, **tensionable braided cables**, standard, **Reinforced** and **Double Zipline Pulleys**, **Cargo Ziplines** (mini-chests, large double chests, filled **Better With Bags** backpacks, 3D firefly lanterns and any vanilla/modded items), a **Zipline Magnet** to move pulleys from a distance, mid-ride **reversing & stopping**, and **Better With Hands**-aware gripping for **Better Than Adventure! v7.3_04**.

- **Modrinth**: https://modrinth.com/mod/bta-zipline
- **GitHub**: https://github.com/PerepeliakDanylo/bta-zipline

## Features
- **6-directional Zipline Anchors** — attach flush to tree trunks, walls, ceilings, fences or floors (hold **Sneak** when placing for an upright post).
- **4-Side Anchor Slots or Hub Mode** — 4 side eyelets per anchor (default) or a centre hub for up to 12 cables (**Options → BTA Zipline**); existing cables are kept when you switch.
- **Cable Tensioner** — tighten or loosen cables in 4 stages (*Slack*, *Normal*, *Taut*, *High-Tension*) to change sag and glide speed (with **Cable Sag** Off it changes the speed only). Optional durability.
- **Pulleys**:
  - **Zipline Pulley** — attaches from either hand (it leaves your hand for the ride and comes back to the same slot); optional wear that grows with speed, uphill angle and cable tension, plus an optional derail risk;
  - **Reinforced Zipline Pulley** — never wears or derails, **+12% top speed**, dark-steel-and-gold models;
  - **Double Zipline Pulley** (and **Reinforced Double**) — two hooks: two items, two chests (merged into one large 54-slot chest, or kept separate), or **ride on one hook with cargo on the other**.
- **Cargo Ziplines**:
  - **Sneak + right-click** an anchor with any pulley to park a cargo pulley at the front of the queue (per-end and per-cable limits, real room on the cable);
  - right-click a parked pulley with a **chest** for a 27-slot mini-chest, or with **any block/item or filled Better With Bags backpack** (full NBT kept) — blocks hang flush, torches and tools hang level, two slabs merge into a full block;
  - **Sneak + right-click with a firefly lantern** hangs a **3D lantern** with fireflies;
  - **Sneak + double right-click** sends cargo along the cable; arrivals slow down and park **at the end of the queue**; parked pulleys **swing aside** when a rider or cargo passes;
  - catch moving cargo items in flight; ride an empty parked pulley empty-handed; punch once to take the cargo off without losing the pulley.
- **Zipline Magnet** — right-click switches **Attract / Repel**; aim at a pulley (up to 29 blocks) and **tap B** to move it one place in its queue or send it off from the queue end, or **hold B** to slide it smoothly along the cable. Options: *Pass Through* / *Push Along*, *To Queue* / *Stay Here*.
- **Riding controls** — look back + **W**, or **S**, to reverse; brake to a full stop (*Never*, *Gentle Slopes*, *Always* — changes apply live); *Ride Start* (Auto-Start / Hold Still), *At Cable End* (Auto-Dismount / Stop at End); **Shift** near an anchor puts you onto it, **Space** jumps off; the pulley handlebar follows your view.
- **Better With Hands** — prioritized-offhand pulleys work; the unused hand is hidden in first person; with both hands busy you ride on a seat.
- **Multiplayer** — dedicated-server safe, with its own entity sync and ride-input packets.
- Fully translated: **English** and **Ukrainian**.

## Crafting Recipes

### Zipline Anchor (×2)
|   | I |   |
|---|---|---|
| P | I | P |
|   | P |   |

- `I` = Iron Ingot, `P` = Any Wood Planks

### Zipline Cable (×2)
| S | I | S |
|---|---|---|
| S | S | S |

- `S` = String, `I` = Iron Ingot

### Zipline Pulley (×1)
|   | I |   |
|---|---|---|
| S |   | S |
| L |   | L |

- `I` = Iron Ingot, `S` = Stick, `L` = Leather

### Reinforced Zipline Pulley (×1)
|   | S |   |
|---|---|---|
| G | P | G |
|   | S |   |

- `S` = Steel Ingot, `G` = Gold Ingot, `P` = Zipline Pulley (any durability)

### Double Zipline Pulley (×1)
| I | I | I |
|---|---|---|
| P |   | P |

- `I` = Iron Ingot, `P` = Zipline Pulley (any durability)

### Reinforced Double Zipline Pulley (×1)
|   | S |   |
|---|---|---|
| G | D | G |
|   | S |   |

- `S` = Steel Ingot, `G` = Gold Ingot, `D` = Double Zipline Pulley (any durability)

or

| S | G | S |
|---|---|---|
| R |   | R |

- `S` = Steel Ingot, `G` = Gold Ingot, `R` = Reinforced Zipline Pulley

### Zipline Magnet (×1)
| R |   | R |
|---|---|---|
| I |   | I |
| I | G | I |

- `R` = Redstone, `I` = Iron Ingot, `G` = Gold Ingot

### Cable Tensioner (×1)
| I |   | I |
|---|---|---|
|   | I |   |
|   | S |   |

- `I` = Iron Ingot, `S` = Stick

### Torch / Redstone Torch / Stick Bundle (×1)
| X | X |
|---|---|
| X | X |

- `X` = Torch, Redstone Torch or Stick; put a bundle in the crafting grid alone to get the 4 items back.

## Dependencies
- **Babric** (`0.18.4-bta.10+`)
- **HalpLibe** (`5.4.0+`)
- **ModMenu** (optional, for the config button in the Mods list)
- **Better With Bags** & **Better With Hands** (optional, compatibility built in)

## Changelog
See [CHANGELOG.md](CHANGELOG.md).
