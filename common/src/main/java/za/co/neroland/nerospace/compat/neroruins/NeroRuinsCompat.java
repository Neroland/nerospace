package za.co.neroland.nerospace.compat.neroruins;

import java.util.Optional;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.platform.Services;
import za.co.neroland.nerospace.progression.StarGuide;

/**
 * Optional NeroRuins hand-off (the Precursor Trail). Nerospace has <b>no dependency on NeroRuins of any kind</b>: no
 * import, no {@code compileOnly}, no manifest entry, no reflection. Everything here is a string id:
 * <ul>
 *   <li>the Star Guide's Precursors chapter reads NeroRuins' player-scope record gates
 *       ({@code neroruins:trail/<world>}, {@code neroruins:trail/complete}) through Neroland Core's
 *       {@code ProgressionGates}, and never opens or checks them for access ({@link StarGuide});</li>
 *   <li>a new Ancient Ruin's loot vault holds one {@code neroruins:starlog_shard}, looked up in the item registry at
 *       generation time; an unregistered id adds nothing ({@link #starlogShard()}).</li>
 * </ul>
 * Without NeroRuins both are inert: the chapter is hidden and the vault keeps its usual loot.
 */
public final class NeroRuinsCompat {

    /** NeroRuins' mod id. */
    public static final String MOD_ID = StarGuide.NERORUINS;

    /** The Starlog Shard NeroRuins registers (a Precursor Trail waypoint). */
    public static final Identifier STARLOG_SHARD = Identifier.fromNamespaceAndPath(MOD_ID, "starlog_shard");

    private static volatile boolean present;

    private NeroRuinsCompat() {
    }

    /** Common init: resolves whether NeroRuins is loaded (once) and the Star Guide's chapter availability. */
    public static void init() {
        present = Services.PLATFORM.isModLoaded(MOD_ID);
        StarGuide.availableMask(); // resolve now, never lazily on a tick
        if (present) {
            NerospaceCommon.LOGGER.info("[Nerospace] NeroRuins found: Precursors Star Guide chapter and Ancient Ruin "
                    + "starlog hand-off enabled.");
        }
    }

    /** Whether NeroRuins is loaded. */
    public static boolean present() {
        return present;
    }

    /**
     * Whether an Ancient Ruin vault gets a Starlog Shard: NeroRuins loaded, the {@code precursorShards} config on and
     * the item registered. Pure.
     */
    public static boolean shardWanted(boolean modLoaded, boolean configOn, boolean itemRegistered) {
        return modLoaded && configOn && itemRegistered;
    }

    /**
     * One Starlog Shard for an Ancient Ruin vault, resolved by id now; {@link ItemStack#EMPTY} when NeroRuins is
     * absent, the config is off or the id is not registered.
     */
    public static ItemStack starlogShard() {
        if (!present || !NerospaceConfig.precursorShards()) {
            return ItemStack.EMPTY;
        }
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(STARLOG_SHARD);
        return shardWanted(true, true, item.isPresent()) ? new ItemStack(item.get(), 1) : ItemStack.EMPTY;
    }
}
