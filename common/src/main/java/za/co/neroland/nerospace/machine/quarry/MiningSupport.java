package za.co.neroland.nerospace.machine.quarry;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.fluid.FluidTank;
import za.co.neroland.nerospace.fluid.NerospaceFluidStorage;
import za.co.neroland.nerospace.module.MachineModules;
import za.co.neroland.nerospace.platform.FluidLookup;

/**
 * The mining rules the Quarry Controller and the Tunnel Bore share: the work interval, the synthetic harvest
 * tool, the atomic output merge, the item auto-eject, the fluid push and the "take a liquid source" rule. Kept in
 * one place so both machines treat a block, a drop and a liquid exactly the same way.
 */
public final class MiningSupport {

    /** Base ticks between work steps at a rate of 1 block per step. */
    public static final int MINE_INTERVAL = 10;
    /** Max mB of buffered fluid pushed to each adjacent fluid store per tick by the auto-eject. */
    public static final long FLUID_EJECT_RATE = 500L;

    private MiningSupport() {
    }

    /**
     * Ticks between single-block work steps: {@link #MINE_INTERVAL} divided by the tier's base blocks per cycle
     * times the Speed modules, the planet's mining speed and the server's machine speed setting.
     */
    public static long miningInterval(MinerTier tier, MachineModules modules, ResourceKey<Level> dimension) {
        double planet = PlanetMiningProfile.forDimension(dimension).speedMultiplier();
        double rate = tier.baseBlocksPerCycle() * modules.speedMultiplier() * planet
                * NerospaceConfig.machineSpeedMultiplier();
        return Math.max(1L, Math.round(MINE_INTERVAL / Math.max(0.01, rate)));
    }

    /** Build the synthetic harvest tool reflecting the Silk-Touch / Fortune modules. */
    public static ItemStack miningTool(ServerLevel level, MachineModules modules) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (modules.silkTouch()) {
            tool.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        } else {
            int fortune = modules.fortuneLevel();
            if (fortune > 0) {
                tool.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), fortune);
            }
        }
        return tool;
    }

    /**
     * Buffers every drop into {@code items[start, start + count)} atomically: either all of them fit and the slots
     * are updated, or nothing changes and {@code false} is returned.
     */
    public static boolean acceptAll(NonNullList<ItemStack> items, int start, int count, List<ItemStack> drops) {
        ItemStack[] sim = new ItemStack[count];
        for (int i = 0; i < count; i++) {
            sim[i] = items.get(start + i).copy();
        }
        for (ItemStack drop : drops) {
            if (!mergeInto(sim, drop.copy())) {
                return false;
            }
        }
        for (int i = 0; i < count; i++) {
            items.set(start + i, sim[i]);
        }
        return true;
    }

    /** Merges {@code stack} into the simulated slots (existing stacks first); true when it all fitted. */
    public static boolean mergeInto(ItemStack[] slots, ItemStack stack) {
        for (int i = 0; i < slots.length && !stack.isEmpty(); i++) {
            ItemStack slot = slots[i];
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int room = Math.min(slot.getMaxStackSize(), 64) - slot.getCount();
                int moved = Math.min(room, stack.getCount());
                if (moved > 0) {
                    slot.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        for (int i = 0; i < slots.length && !stack.isEmpty(); i++) {
            if (slots[i].isEmpty()) {
                slots[i] = stack.copy();
                stack.setCount(0);
            }
        }
        return stack.isEmpty();
    }

    /** Pushes the output stacks {@code items[start, start + count)} into a neighbour container (best-effort merge). */
    public static void ejectInto(NonNullList<ItemStack> items, int start, int count, Container target) {
        for (int i = 0; i < count; i++) {
            ItemStack stack = items.get(start + i);
            if (stack.isEmpty()) {
                continue;
            }
            for (int t = 0; t < target.getContainerSize() && !stack.isEmpty(); t++) {
                if (!target.canPlaceItem(t, stack)) {
                    continue;
                }
                ItemStack dest = target.getItem(t);
                if (dest.isEmpty()) {
                    target.setItem(t, stack.copy());
                    stack.setCount(0);
                } else if (ItemStack.isSameItemSameComponents(dest, stack)) {
                    int room = Math.min(dest.getMaxStackSize(), target.getMaxStackSize()) - dest.getCount();
                    int moved = Math.min(room, stack.getCount());
                    if (moved > 0) {
                        dest.grow(moved);
                        stack.shrink(moved);
                    }
                }
            }
            items.set(start + i, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        target.setChanged();
    }

    /**
     * Pushes up to {@link #FLUID_EJECT_RATE} mB of the buffered fluid into each adjacent fluid store.
     *
     * @return whether any fluid moved
     */
    public static boolean pushFluid(ServerLevel level, BlockPos pos, FluidTank tank) {
        Fluid fluid = tank.getFluid();
        if (tank.getAmount() <= 0 || fluid == Fluids.EMPTY) {
            return false;
        }
        boolean moved = false;
        for (Direction dir : Direction.values()) {
            if (tank.getAmount() <= 0) {
                break;
            }
            NerospaceFluidStorage dest = FluidLookup.INSTANCE.find(level, pos.relative(dir), dir.getOpposite());
            if (dest == null) {
                continue;
            }
            long offered = Math.min(FLUID_EJECT_RATE, tank.getAmount());
            long accepted = dest.fill(fluid, offered, false);
            if (accepted > 0) {
                tank.drain(accepted, false);
                moved = true;
            }
        }
        return moved;
    }

    /**
     * Clears one liquid source block, buffering its 1000 mB when there is room and silently discarding it when
     * there isn't (or with an Evaporator module installed). It has no failure mode on purpose: a machine that
     * waits for tank room in front of an ocean would stall forever, and {@link FluidTank#fill} refuses a second
     * fluid outright. The caller removes the block.
     */
    public static void absorbSource(FluidTank tank, FluidState fluidState, boolean evaporate) {
        if (evaporate) {
            return;
        }
        Fluid fluid = fluidState.getType();
        // All-or-nothing per source block: a partial fill would leave a fraction of a bucket in the
        // buffer that no bucket/tank round-trip can ever square up.
        if (tank.fill(fluid, 1000, true) >= 1000) {
            tank.fill(fluid, 1000, false);
        }
    }
}
