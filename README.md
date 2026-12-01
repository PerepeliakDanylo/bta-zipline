# BTA Zipline

Adds **6-directional Zipline Anchors**, **tensionable braided cables**, a handlebar **Zipline Pulley**, and **Cargo Ziplines** (mini-chests & any vanilla/modded items) for **Better Than Adventure! v7.3_04**.

- **Modrinth**: https://modrinth.com/mod/bta-zipline
- **GitHub**: https://github.com/PerepeliakDanylo/bta-zipline

## Features
- **6-directional Zipline Anchors** — attaches flush to tree trunks, walls, ceilings, fences, or floors (hold **Sneak** when placing to place an upright post anywhere).
- **4-Side Anchor Slots or Hub Mode** — toggle between 4 distinct side eyelets per anchor (default) or center hub mode up to 12 cables in **Options → BTA Zipline** without losing existing cables.
- **Cable Tensioning (`Cable Tensioner` wrench)** — tighten or loosen cables across 4 stages (*Slack*, *Normal*, *Taut*, *High-Tension*) to control cable sag and glide speed.
- **Cargo & Freight Ziplines** — **Sneak + Right-Click** an anchor with a **Zipline Pulley** to park up to 3 cargo pulleys on a cable (configurable 1–5):
  - Right-click any parked pulley with a **Chest** (any vanilla/painted/modded `BlockLogicChest`) to hang a miniature 27-slot chest, or with **any item/block** (supports modded items too) to suspend it;
  - Smart outermost-slot loading automatically fills the leading free pulley when clicking with cargo;
  - Right-click a hanging chest to open its inventory; right-click a hanging item to take it;
  - **Sneak + double Right-Click** a parked cargo pulley to dispatch it smoothly across valleys or uphill (speed reacts to cargo weight, cable angle, and tension).
- **Momentum Physics & Bare-Hand Balance** — ride full-speed safely with the **Zipline Pulley**, or slide empty-handed at reduced speed with optional friction rope-burn damage.
- **In-Game Options Menu & ModMenu** — live configuration saved to `config/bta_zipline.cfg`, bundled with **English (`en_US`)** and **Ukrainian (`uk_UA`)** localizations, Client & Dedicated Server compatible.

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
