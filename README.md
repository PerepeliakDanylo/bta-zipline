# BTA Zipline

Adds **6-directional Zipline Anchors**, **tensionable braided cables**, standard & **Reinforced Zipline Pulleys**, **Cargo Ziplines** (mini-chests, filled **Better With Bags** backpacks, & any vanilla/modded items), mid-ride **reversing & dynamic mid-cable stopping**, and **Better With Hands**-aware bare-hand gripping for **Better Than Adventure! v7.3_04**.

- **Modrinth**: https://modrinth.com/mod/bta-zipline
- **GitHub**: https://github.com/PerepeliakDanylo/bta-zipline

## Features
- **6-directional Zipline Anchors** — attaches flush to tree trunks, walls, ceilings, fences, or floors (hold **Sneak** when placing for an upright post).
- **4-Side Anchor Slots or Hub Mode** — toggle between 4 distinct side eyelets per anchor (default) or center hub mode up to 12 cables in **Options → BTA Zipline** without losing existing cables.
- **Cable Tensioning (`Cable Tensioner` wrench)** — tighten or loosen cables across 4 stages (*Slack*, *Normal*, *Taut*, *High-Tension*) to control cable sag and glide speed (also clearly reports speed multiplier when visual **Cable Sag** is Off).
- **Standard & Reinforced Zipline Pulleys**:
  - **Zipline Pulley** glides smoothly with optional durability wear;
  - **Reinforced Zipline Pulley** (crafted from any **Zipline Pulley** + **Steel Ingots** + **Gold Ingots**) has **zero durability wear**, a **+12% top-speed boost**, and a dark steel + gold visual model on both rider and cargo trolleys.
- **Cargo & Freight Ziplines**:
  - **Sneak + Right-Click** an anchor with any pulley to park up to 5 cargo pulleys on a cable;
  - Right-click a parked pulley with a **Chest** for a 27-slot mini-chest, or with **any vanilla/modded item or filled Better With Bags backpack** (full NBT contents preserved!);
  - **Dynamic spacing** — empty pulleys cluster closely together while loaded ones automatically slide slightly apart to prevent chest/item clipping, then slide back closer once unloaded;
  - **Mid-transit catching** — right-click a moving cargo item on the cable to snatch it mid-flight while the empty pulley continues safely to park at the destination anchor (neither empty nor loaded pulleys ever drop off at the anchor);
  - **Direct riding** — right-click an empty parked pulley with an empty hand to ride it immediately and re-park it at the destination anchor; punch loaded cargo once to detach cargo without losing the pulley.
- **Mid-Ride Controls, Reversing, Hovering & Smooth Pulley Rotation**:
  - Look backward + press **`W`**, or brake with **`S`** past zero to **reverse direction mid-cable**;
  - Brake to a **full mid-cable stop** (configurable: *Never*, *Gentle Slopes Only*, *Always* — updates **live** if changed mid-hang in Options!);
  - Pulley handlebar smoothly rotates to follow the rider's camera yaw (toggleable in Options).
- **Bare-Hand Sliding & Better With Hands Compatibility**:
  - Slide empty-handed with optional friction rope-burn damage;
  - Dynamically renders **2 hands** (both free), **left/right free hand** (when holding an item in one hand or offhand), or an overhead **collar/head grip** (when both hands hold items with **Better With Hands**).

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

### Cable Tensioner (×1)
| I |   | I |
|---|---|---|
|   | I |   |
|   | S |   |

- `I` = Iron Ingot, `S` = Stick

## Dependencies
- **Babric** (`0.18.4-bta.10+`)
- **HalpLibe** (`5.4.0+`)
- **ModMenu** (optional, for config button in Mods list)
- **Better With Bags** & **Better With Hands** (optional compatibility built-in)
