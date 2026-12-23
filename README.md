# Clover Craft Addon - New Grimoires

Adds five grimoires to **Clover Craft 0.4.0 (NeoForge 1.21.1)**:

| Grimoire | Base | Form 1 | Form 2 |
|---|---|---|---|
| **Patri** (Light Magic, bright light katana) | Light elf | **Dark Elf** (Demon Light Magic) | **Blacklight** (despair) |
| **Solene** (Sun & Moon Magic) | Sun & Moon | **Mana Zone** | **Solaris** (day) / **Lunaris** (night) |
| **Magna Swing** (Fire Magic) | Fire | **Soul Chain Deathmatch** | **Anti-Magic** |
| **Conrad Leto** (Key Magic, Elsdocia) | Key Magic | **Elsdocia Synchronization** | **Elemental Compound** |
| **Sheara** (Tidal Blade) | Uniform duelist | **Tide Bond** (armour, thruster flight) | **Lumen** (dual blades) |

Every character has 5 skills per form (the same 5-slot / rank-unlock layout as the base characters),
full melee combos, dashes, guard, transformations and revert.

## Build with GitHub (no local setup)

1. Create a **private** GitHub repo.
2. Upload the contents of `batch_1` ... `batch_5` (any order, keep folder structure, merge into the repo root; if you already uploaded an older version, overwrite the files).
   `batch_1` already contains `libs/clovercraft-0.4.0-compile-stub.jar` (classes only, 4 MB), so you do NOT need to upload the 68 MB mod jar.
3. Open the **Actions** tab. The workflow `Build addon jar` runs on every push (or press *Run workflow*).
4. When it finishes, open the run and download the artifact **cloveraddon-jar**. Put `cloveraddon-0.1.0.jar` in your `mods` folder next to Clover Craft, GeckoLib and Photon.

If `.github/workflows/build.yml` did not upload (hidden folder), use *Add file > Create new file*, type
`.github/workflows/build.yml` as the name and paste the file's contents.

## In game

* Creative tab **Clover Craft: New Grimoires** has the three grimoires (right-click to bind), or run `/cloveraddon bind patri|solene|magna|conrad|sheara` (op).
* Skills unlock by rank exactly like the base mod: base skills at ranks 1-6, form 1 at rank 7, form 2 at rank 10.
  Use the base mod's `rank` admin command to jump ahead while testing.
* Solene's form 2 is chosen when you transform: day = Solaris, night = Lunaris.
* Conrad: Janus Baptism locks a target's grimoire and stores it in your keys (up to 6, for 60 s). Janus Abigail's doors hit harder per stored grimoire, and Doom's Gate spends them all (and a chunk of your health) for a meteor.

## Notes

* This addon reuses the rigs, animation clips and sounds of Yami (Patri, with a customized light katana), Noelle (Solene) and Luck (Magna: no shoes, no thunder-god gloves, glowing fire knuckle bars only during Soul Chain Deathmatch) with new
  textures, new geometry (Solaris halo/lance/shield, Lunaris crescent/glaives), new moves and new spell logic.
  It contains derived Clover Craft assets, so keep the repo private and do not redistribute it.
* Unofficial fan project. Black Clover belongs to Yuki Tabata / Shueisha.

## What changed in 0.2 (polish pass)

* Kits now match the source kits they borrow from: auto-sheathe, meter regen, air guard and base-form damage edge (Patri / Conrad / Solene).
* Balance: every skill now follows a per-slot damage, cost and cooldown tier (ultimates 60-125 damage, regular skills 25-55).
* Effects: ground decals, beam lines and helixes, impact frames on ultimates, shockwave rings, lingering embers, ornate key doors, richer mana zones and a denser Doom's Gate meteor.
* Models: every custom part has directional shading (light top, darker underside) and extra detail (Elsdocia inlays and crystal facets, greatsword veins, feathered wings, jewelled keyhole, Solaris shield emblem).
* Icons: soft shadow, gradient and rim light, with card artifacts removed.

## Soul Chain Deathmatch (0.3)

Rebuilt from the anime (episode 175):

* **Rune Array** (first Soul Chain skill) draws the big blue rune array on the ground and *arms* your next chain for 45 s.
* **Soul Chain Fireball** links you to the target. Armed = a true Deathmatch (60 s, half their power, +35% damage to them, 14 block leash). Unarmed = a weak 15 s link. It has a long cooldown, like the one-use spell it is.
* The chain is drawn in 3D: a glowing blue-white chain growing out of a rune circle on your chest to a matching circle on the target's chest, with light threads whipping around at the start. It hangs loose when you are close and pulls straight and white-hot when taut.
* When the target drops below 40% health the chain **surges** orange (embers, +25% damage). Below 40% health yourself you get **guts** (resistance and strength while chained).
* Hits leave embers on the target. Flame punches draw a flame ring and a fire jet at the fist. Glowing orange knuckle bars appear on your fists in this form.
* The chain shatters into embers when it ends. Straining past the leash pulls the target back and confuses them.

## Sheara (0.4)

An original duelist: a crescent-hilt tidal blade that lengthens, a Tide Bond armour form and a Lumen form with a second blade.

* **Base:** Threadpiercer (high-speed thrust), Crimson Rip (dash slash), **Whirling Fan** (unblockable spin that breaks guards), **Reaper Lunge** (carries an enemy across the arena into a wall splat) and Hilt Extension (the blade grows longer).
* **Tide Bond:** Whirling Fan Wave (wide super spin), Shockwave Salvo (cones of force that blast enemies into walls for bonus damage), Valor Surge (spends meter for speed and damage), Aura Burst (blow-back burst) and Bond Thrust. Her boots become thrusters with jet exhaust while she flies.
* **Lumen:** Lumen Wave Slash, Lance Slash (piercing slashes), Twin Blade Crossrend (crossed blades trap, then shear defences apart), Resonance Pulse (shockwave that knocks back projectiles and strips buffs) and the ultimate **Zenith Severance** (launches the target skyward, shreds them with slashes, then severs them with giant crossing blades).
