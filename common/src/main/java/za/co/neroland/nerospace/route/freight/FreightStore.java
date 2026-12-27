package za.co.neroland.nerospace.route.freight;

import java.util.Objects;
import java.util.stream.Stream;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;
import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerospace.NerospaceCommon;

/**
 * The goods other mods gave Nerospace to carry. They are here, and nowhere else, from the moment they are handed over
 * until they are collected. Goods, places and times only: it never says who sent them.
 */
public final class FreightStore extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "freight");
    public static final String RECOVERY_NAME = "nerospace:freight";

    /**
     * Reads the hold and leaves out only what can't be read, such as a stack of an item whose mod was removed. Core's
     * own codec would refuse the whole hold for it. It names the item codec only when used, so that loading this class
     * never needs the item registry.
     */
    static final Codec<FreightHold> TOLERANT_HOLD = new Codec<>() {
        @Override
        public <T> DataResult<Pair<FreightHold, T>> decode(DynamicOps<T> ops, T input) {
            DataResult<Pair<FreightHold, T>> whole = FreightHold.CODEC.decode(ops, input);
            return whole.result().isPresent() ? whole : FreightHold.CODEC.decode(ops, readable(ops, input));
        }

        @Override
        public <T> DataResult<T> encode(FreightHold hold, DynamicOps<T> ops, T prefix) {
            return FreightHold.CODEC.encode(hold, ops, prefix);
        }
    };

    public static final SavedDataType<FreightStore> TYPE = SavedDataCompat.type(ID, FreightStore::new, codec());

    private final FreightHold hold;

    public FreightStore() {
        this(new FreightHold());
    }

    private FreightStore(FreightHold hold) {
        this.hold = hold;
        hold.onChange(this::setDirty);
    }

    public static FreightStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), TYPE, FreightStore::new, RECOVERY_NAME);
    }

    public static Codec<FreightStore> codec() {
        return RecordCodecBuilder.create(inst -> inst.group(
                TOLERANT_HOLD.fieldOf("hold").forGetter(FreightStore::hold)
        ).apply(inst, FreightStore::new));
    }

    public FreightHold hold() {
        return this.hold;
    }

    private static <T> T readable(DynamicOps<T> ops, T input) {
        Dynamic<T> data = new Dynamic<>(ops, input);
        Stream<Dynamic<T>> shipments = data.get("shipments").asStream()
                .map(shipment -> withStacks(ops, shipment))
                .filter(shipment -> FreightHold.CODEC.parse(ops, data.set("shipments",
                        data.createList(Stream.of(shipment))).getValue()).result().isPresent());
        return data.set("shipments", data.createList(shipments)).getValue();
    }

    private static <T> Dynamic<T> withStacks(DynamicOps<T> ops, Dynamic<T> shipment) {
        return shipment.set("goods", shipment.createList(shipment.get("goods").asStream()
                .filter(Objects::nonNull)
                .filter(stack -> ItemStack.CODEC.parse(ops, stack.getValue()).result().isPresent())));
    }
}
