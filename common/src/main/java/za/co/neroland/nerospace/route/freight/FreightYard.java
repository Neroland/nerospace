package za.co.neroland.nerospace.route.freight;

import java.util.Collection;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerospace.route.PadRecord;

/** What {@link CargoPadFreight} needs from the world. {@link ServerYard} is the real one. */
interface FreightYard {

    /** A pad's answer, and the fuel its docked rocket holds when it is {@code READY}. */
    record Look(FreightRules.Berth berth, int fuel) {
    }

    /** Whether the server lets Cargo Rockets carry freight. */
    boolean open();

    /** The goods in our care. */
    FreightHold hold();

    /** Every registered Cargo Pad whose world exists, lowest id first. */
    Collection<PadRecord> pads();

    /** Looks at a pad without loading anything. */
    Look look(PadRecord pad);

    double gravity(ResourceKey<Level> dimension);

    /** The most stacks one rocket takes. */
    int slots();

    long now();

    /** Sends the docked rocket up; it comes home after {@code ticks}. False when it did not leave. */
    boolean launch(PadRecord origin, int fuel, int ticks);

    /** Shows the rocket setting down, if anyone could see it. */
    void setDown(PadRecord destination);
}
