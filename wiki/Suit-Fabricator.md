# Suit Fabricator

The Suit Fabricator (`nerospace:suit_fabricator`) is where a Pathfinder Suit is fitted.

Put a suit piece in the left slot and a module, weave, lining or frame plating in the right slot, then press **Fit**. **Remove Module** takes out the last installed module and puts it back in your inventory. **Clear Weave** strips the piece's weave; the weave is not returned. The gauge on the left is the Fabricator's energy (hover it for the amount), and the **?** in the title row repeats these steps.

It also:

- converts a legacy suit piece as soon as you put it in the slot
- applies Mk II, Mk III and Mk IV frame plating, in order, keeping what is already installed
- charges a chest piece from its energy buffer

Every face accepts Core energy (the input preset). The charge rate is `suit.fabricatorChargeRate` (default 2,000 FE per tick).

Recipe: Nerosteel Ingot, glass, Nerosteel Ingot on the top row; Nerosteel Ingot, Crafting Table, Nerosteel Ingot in the
middle; three Nerosteel Ingots on the bottom.

## Suit Dock

The Suit Dock (`nerospace:suit_dock`) is a charging plinth. A player standing on it charges the suit chest they are wearing, from the dock's own energy buffer. Every face accepts Core energy. The rate is `suit.dockChargeRate` (default 500 FE per tick).

Recipe: eight Nerosteel Ingots around one Redstone dust.
