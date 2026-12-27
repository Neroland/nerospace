package za.co.neroland.nerospace.route.freight;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Function;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.freight.Freight;
import za.co.neroland.nerolandcore.freight.FreightHold;
import za.co.neroland.nerolandcore.freight.FreightPlace;
import za.co.neroland.nerolandcore.freight.FreightProvider;
import za.co.neroland.nerolandcore.freight.FreightQuote;
import za.co.neroland.nerolandcore.freight.FreightState;
import za.co.neroland.nerolandcore.freight.FreightStatus;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.route.CargoFormulas;
import za.co.neroland.nerospace.route.CargoRocketEntity;
import za.co.neroland.nerospace.route.PadRecord;
import za.co.neroland.nerospace.telemetry.NerospaceTelemetry;

/**
 * Carries goods for other mods by Cargo Rocket (Core 1.39.0's freight contract). The docked rocket at the sender's
 * Cargo Pad makes a round trip: it is an ordinary flight with an empty hold that ends on its own pad, so it never needs
 * the far pad to be free. The goods themselves stay in {@link FreightStore} until they are collected, so nothing that
 * happens to a rocket, a pad or the server can lose or copy them.
 *
 * <p>Only pads without an owner and public pads are used ({@link FreightRules#usable}): the contract names no player,
 * so there is no way to tell whether a private pad's owner agrees.
 */
public final class CargoPadFreight implements FreightProvider {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "cargo_rocket");

    private static final CargoPadFreight INSTANCE = new CargoPadFreight(ServerYard::new);

    private final Function<MinecraftServer, FreightYard> yards;

    CargoPadFreight(Function<MinecraftServer, FreightYard> yards) {
        this.yards = yards;
    }

    /** The provider Core knows. */
    public static CargoPadFreight instance() {
        return INSTANCE;
    }

    public static void register() {
        try {
            Freight.register(INSTANCE);
        } catch (RuntimeException e) {
            NerospaceCommon.LOGGER.warn("[Nerospace] Freight by Cargo Rocket is off: it could not register.", e);
            NerospaceTelemetry.captureHandledException(e, "freight", "register");
        }
    }

    /** Once a second: lands what is due, sends up what waits, and gives back what can't be flown. */
    public static void tick(MinecraftServer server) {
        try {
            INSTANCE.run(server);
        } catch (RuntimeException e) {
            NerospaceCommon.LOGGER.warn("[Nerospace] The freight tick failed; it will retry.", e);
            NerospaceTelemetry.captureHandledException(e, "freight", "tick");
        }
    }

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public String nameKey() {
        return "entity.nerospace.cargo_rocket";
    }

    @Override
    public Optional<FreightQuote> quote(MinecraftServer server, FreightPlace from, FreightPlace to) {
        FreightYard yard = this.yards.apply(server);
        PadRecord destination = destination(yard, from, to);
        if (destination == null) {
            return Optional.empty();
        }
        FreightQuote best = null;
        for (PadRecord origin : yard.pads()) {
            FreightQuote quote = usable(origin, from) ? quote(yard, origin, destination) : null;
            if (quote != null && (best == null || quote.ticks() < best.ticks())) {
                best = quote;
            }
        }
        return Optional.ofNullable(best);
    }

    @Nullable
    private FreightQuote quote(FreightYard yard, PadRecord origin, PadRecord destination) {
        FreightYard.Look look = yard.look(origin);
        if (!look.berth().promising()) {
            return null;
        }
        // A pad nobody can see, or whose rocket is out, may have a full tank by the time the goods go.
        int fuel = look.berth() == FreightRules.Berth.READY ? look.fuel() : CargoRocketEntity.FUEL_CAPACITY;
        int stacks = FreightRules.maxStacks(yard.slots(), fuel, units -> fuel(yard, origin, destination, units));
        int ticks = travel(yard, origin, destination);
        int ahead = look.berth() == FreightRules.Berth.AWAY ? 1 : 0;
        for (FreightHold.Shipment waiting : yard.hold().shipments()) {
            if (waiting.state() == FreightState.WAITING && usable(origin, waiting.from())) {
                ahead++;
            }
        }
        long queue = FreightRules.queueTicks(ahead, 2L * ticks);
        return stacks == 0 || queue >= FreightRules.WAIT_LIMIT ? null : new FreightQuote(ID, queue + ticks, stacks);
    }

    @Override
    public OptionalLong accept(MinecraftServer server, FreightPlace from, FreightPlace to, List<ItemStack> goods) {
        Optional<FreightQuote> quote = quote(server, from, to);
        // Counted by weight as well: a stack of more than 64 is heavier than the quote allows for one.
        if (quote.isEmpty() || goods.isEmpty() || goods.size() > quote.get().maxStacks()
                || CargoFormulas.massUnits(goods) > quote.get().maxStacks()) {
            return OptionalLong.empty();
        }
        FreightYard yard = this.yards.apply(server);
        return yard.hold().accept(from, to, goods, FreightRules.waitingNote(yard.now()));
    }

    @Override
    public FreightStatus status(MinecraftServer server, long number) {
        return this.yards.apply(server).hold().status(number);
    }

    @Override
    public List<ItemStack> collect(MinecraftServer server, long number) {
        return this.yards.apply(server).hold().collect(number);
    }

    @Override
    public boolean recall(MinecraftServer server, long number) {
        return this.yards.apply(server).hold().recall(number);
    }

    void run(MinecraftServer server) {
        FreightYard yard = this.yards.apply(server);
        FreightHold hold = yard.hold();
        for (FreightHold.Shipment shipment : hold.shipments()) {
            if (shipment.state() == FreightState.MOVING && shipment.arrives() <= yard.now()) {
                land(yard, hold, shipment);
            } else if (shipment.state() == FreightState.WAITING) {
                send(yard, hold, shipment);
            }
        }
    }

    /** Chunks play no part here: time passes for a rocket whether or not anyone is near. */
    private static void land(FreightYard yard, FreightHold hold, FreightHold.Shipment shipment) {
        int aimedAt = FreightRules.pad(shipment.carrier());
        PadRecord pad = null;
        for (PadRecord candidate : yard.pads()) {
            if (usable(candidate, shipment.to()) && (pad == null || candidate.id() == aimedAt)) {
                pad = candidate;
            }
        }
        if (pad == null) {
            hold.turnBack(shipment.number()); // no pad there will have them any more
        } else if (hold.arrive(shipment.number())) {
            yard.setDown(pad);
        }
    }

    private static void send(FreightYard yard, FreightHold hold, FreightHold.Shipment shipment) {
        PadRecord destination = destination(yard, shipment.from(), shipment.to());
        List<PadRecord> origins = yard.pads().stream().filter(pad -> usable(pad, shipment.from())).toList();
        if (!yard.open() || destination == null || origins.isEmpty()
                || FreightRules.waitedTooLong(FreightRules.since(shipment.carrier()), yard.now())) {
            hold.recall(shipment.number());
            return;
        }
        for (PadRecord origin : origins) {
            FreightYard.Look look = yard.look(origin);
            int fuel = fuel(yard, origin, destination, CargoFormulas.massUnits(shipment.goods()));
            int ticks = travel(yard, origin, destination);
            if (look.berth() == FreightRules.Berth.READY && look.fuel() >= fuel
                    && yard.launch(origin, fuel, 2 * ticks)) {
                hold.depart(shipment.number(), yard.now(), yard.now() + ticks,
                        FreightRules.flyingNote(destination.id()));
                return;
            }
        }
    }

    /** The pad goods for {@code to} land on, or null when freight is off, the places touch or there is none. */
    @Nullable
    private static PadRecord destination(FreightYard yard, FreightPlace from, FreightPlace to) {
        if (!yard.open() || from.overlaps(to)) {
            return null;
        }
        return yard.pads().stream().filter(pad -> usable(pad, to)).findFirst().orElse(null);
    }

    private static boolean usable(PadRecord pad, FreightPlace place) {
        return FreightRules.usable(pad.owner(), pad.isPublic()) && place.contains(pad.dimension(), pad.pos());
    }

    /** There with the goods, and back empty. */
    private static int fuel(FreightYard yard, PadRecord origin, PadRecord destination, int massUnits) {
        return CargoFormulas.fuelMb(massUnits, yard.gravity(origin.dimension()))
                + CargoFormulas.fuelMb(0, yard.gravity(destination.dimension()));
    }

    private static int travel(FreightYard yard, PadRecord origin, PadRecord destination) {
        return CargoFormulas.travelTicks(yard.gravity(origin.dimension()), yard.gravity(destination.dimension()),
                origin.dimension().equals(destination.dimension()));
    }
}
