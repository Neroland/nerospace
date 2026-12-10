# NeroRuins

NeroRuins fills the worlds with the ruins of the Survey and the Halcyon expedition. It is optional: Nerospace never
needs it, and nothing in Nerospace is locked behind it. When both are installed they share one story, the
**Precursor Trail**, which leads from Luna out to Pluto.

## What Nerospace adds when NeroRuins is present

### The Precursors chapter

The [Star Guide](Star-Guide) gains a **Precursors** chapter at the end of its rail, with one step per trail world
(Luna, Mars, Cindara, Nyxara, Europa, Titan, Pluto) and a final **Origin** step. Each step lights up when NeroRuins
records that you reached that point of the trail. The guide only reads that record; it never decides it, and it never
blocks a rocket, a planet or a recipe.

The chapter appears only when the server runs NeroRuins. Without it, the chapter is hidden and the Star Guide's
step totals (in the game and in the companion app) stay as they were.

### Starlog Shards in Ancient Ruins

Nerospace's own [Ancient Ruin](Alien-Structures#ancient-ruin) keeps generating as before. With NeroRuins installed,
each newly generated ruin's vault also holds one **Starlog Shard**, a minor waypoint on the trail. Ruins that
generated before NeroRuins was added are not changed. Turn this off with the `precursorShards` setting in
[Configuration](Configuration).

## Where the ruins appear

Nerospace lists its worlds' biomes in Neroland Core's shared space biome tags (see
[Neroland Core](Neroland-Core#shared-space-biome-tags)), which is how NeroRuins finds ground on every Nerospace world.
Which ruins stand on which world is described in NeroRuins' own documentation.

## Privacy

Nerospace stores nothing new for this integration. Trail progress belongs to NeroRuins and Neroland Core; Nerospace
only reads your own progress to show your own Star Guide (and your own Star Guide progress in the companion app).
