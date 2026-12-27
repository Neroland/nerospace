package za.co.neroland.nerospace.route.freight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//? if <1.20.3 {
/*import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightQuote;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerospace.route.PadRecord;
import za.co.neroland.nerospace.route.freight.FreightRules.Berth;

/**
 * Which pads freight uses. Item stacks need a running game, so the goods themselves are checked by
 * {@code FreightClientGameTest}, with Core's FreightConformance.
 */
class CargoPadFreightTest {

    //? if <1.20.3 {
    /*static {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }
    *///?}

    private static final ResourceKey<Level> HOME = dim("home");
    private static final ResourceKey<Level> MOON = dim("moon");
    private static final FreightPlace HERE = new FreightPlace(HOME, new BlockPos(0, 64, 0), 32);
    private static final FreightPlace THERE = new FreightPlace(MOON, new BlockPos(500, 80, 500), 32);

    private final Yard yard = new Yard();
    private final CargoPadFreight freight = new CargoPadFreight(server -> this.yard);

    private static ResourceKey<Level> dim(String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("freighttest", path));
    }

    private static PadRecord pad(int id, FreightPlace place, String owner, boolean isPublic) {
        return new PadRecord(id, "Pad", place.dimension().identifier().toString(), place.centre().offset(id, 0, 0),
                owner, isPublic, List.of());
    }

    private Optional<FreightQuote> quote() {
        return this.freight.quote(null, HERE, THERE);
    }

    @Test
    void anUnseenPadCountsAndAWorldlessListDoesNot() {
        assertTrue(quote().isEmpty());
        this.yard.pads.add(pad(1, HERE, "", false));
        assertTrue(quote().isEmpty(), "no pad at the far end");
        this.yard.pads.add(pad(2, THERE, "", false));
        FreightQuote quote = quote().orElseThrow();
        assertEquals(CargoPadFreight.ID, quote.provider());
        assertEquals(18, quote.maxStacks());
        assertTrue(quote.ticks() > 0);
    }

    @Test
    void somebodyElsesPrivatePadIsNeverUsed() {
        this.yard.pads.add(pad(1, HERE, "someone", false));
        this.yard.pads.add(pad(2, THERE, "", false));
        assertTrue(quote().isEmpty(), "at the origin");
        this.yard.pads.set(0, pad(1, HERE, "someone", true));
        assertTrue(quote().isPresent());
        this.yard.pads.set(1, new PadRecord(2, "Pad", MOON.identifier().toString(), THERE.centre(), "someone", false,
                List.of("a friend")));
        assertTrue(quote().isEmpty(), "at the destination, even with an access list");
    }

    @Test
    void theRocketAtHandDecides() {
        this.yard.pads.add(pad(1, HERE, "", false));
        this.yard.pads.add(pad(2, THERE, "", false));
        long alone = quote().orElseThrow().ticks();
        this.yard.looks.put(1, new FreightYard.Look(Berth.AWAY, 0));
        assertEquals(3 * alone, quote().orElseThrow().ticks(), "it has to come home first");
        for (Berth none : new Berth[] {Berth.NO_ROCKET, Berth.IN_USE, Berth.PAD_TOO_SMALL}) {
            this.yard.looks.put(1, new FreightYard.Look(none, 12_000));
            assertTrue(quote().isEmpty(), none.name());
        }
        this.yard.looks.put(1, new FreightYard.Look(Berth.READY, 100));
        assertTrue(quote().isEmpty(), "an empty tank");
        this.yard.pads.add(pad(3, HERE, "", false));
        assertTrue(quote().isPresent(), "the next pad has one");
    }

    @Test
    void placesThatTouchAndASwitchedOffServerGetNoQuote() {
        this.yard.pads.add(pad(1, HERE, "", false));
        this.yard.pads.add(pad(2, HERE, "", false));
        this.yard.pads.add(pad(3, THERE, "", false));
        assertTrue(this.freight.quote(null, HERE, HERE).isEmpty());
        this.yard.open = false;
        assertTrue(quote().isEmpty());
    }

    @Test
    void nothingUnknownIsHandedOut() {
        assertTrue(this.freight.accept(null, HERE, THERE, List.of()).isEmpty());
        assertEquals(FreightState.UNKNOWN, this.freight.status(null, -7).state());
        assertTrue(this.freight.collect(null, -7).isEmpty());
        assertTrue(!this.freight.recall(null, -7));
        this.freight.run(null);
        assertTrue(this.yard.hold.isEmpty());
    }

    private static final class Yard implements FreightYard {
        private final List<PadRecord> pads = new ArrayList<>();
        private final Map<Integer, Look> looks = new HashMap<>();
        private final FreightHold hold = new FreightHold();
        private boolean open = true;

        @Override
        public boolean open() {
            return this.open;
        }

        @Override
        public FreightHold hold() {
            return this.hold;
        }

        @Override
        public Collection<PadRecord> pads() {
            return this.pads;
        }

        @Override
        public Look look(PadRecord pad) {
            return this.looks.getOrDefault(pad.id(), new Look(Berth.UNSEEN, 0));
        }

        @Override
        public double gravity(ResourceKey<Level> dimension) {
            return 1.0D;
        }

        @Override
        public int slots() {
            return 18;
        }

        @Override
        public long now() {
            return 0;
        }

        @Override
        public boolean launch(PadRecord origin, int fuel, int ticks) {
            return false;
        }

        @Override
        public void setDown(PadRecord destination) {
        }
    }
}
