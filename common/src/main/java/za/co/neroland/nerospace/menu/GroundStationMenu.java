package za.co.neroland.nerospace.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.map.MapEvents;
import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.api.NerospaceVisits;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.link.NerospaceLinkEvents;
import za.co.neroland.nerospace.map.NerospaceMapLayers;
import za.co.neroland.nerospace.meteor.MeteorEventManager;
import za.co.neroland.nerospace.meteor.MeteorEvents;
import za.co.neroland.nerospace.network.GroundStationViewPayload;
import za.co.neroland.nerospace.network.ModNetwork;
import za.co.neroland.nerospace.network.SatelliteNoticePayload;
import za.co.neroland.nerospace.progression.SpaceDeeds;
import za.co.neroland.nerospace.registry.ModDimensions;
import za.co.neroland.nerospace.registry.ModMenuTypes;
import za.co.neroland.nerospace.rocket.Destinations;
import za.co.neroland.nerospace.route.PadRecord;
import za.co.neroland.nerospace.route.RouteRegistry;
import za.co.neroland.nerospace.route.SatelliteLift;
import za.co.neroland.nerospace.satellite.DishRecord;
import za.co.neroland.nerospace.satellite.GroundReach;
import za.co.neroland.nerospace.satellite.GroundStationBlockEntity;
import za.co.neroland.nerospace.satellite.SatelliteContent;
import za.co.neroland.nerospace.satellite.SatelliteRecord;
import za.co.neroland.nerospace.satellite.SatelliteRegistry;
import za.co.neroland.nerospace.satellite.SatelliteRules;
import za.co.neroland.nerospace.satellite.SatelliteTicker;
import za.co.neroland.nerospace.satellite.SatelliteType;
import za.co.neroland.nerospace.satellite.SurveyRules;
import za.co.neroland.nerospace.satellite.SurveyStore;
import za.co.neroland.nerospace.satellite.WatchRules;
import za.co.neroland.nerospace.suit.SuitRateLimit;
import za.co.neroland.nerospace.world.station.StationServices;

/**
 * The Ground Station: one slot for the next satellite, and buttons that only ask. The server keeps which world and which
 * satellite the viewer picked, works out what the screen shows, and checks reach, ownership and the launch again on
 * every press.
 */
public class GroundStationMenu extends AbstractContainerMenu {

    public static final int BUTTON_WORLD_PREV = 0;
    public static final int BUTTON_WORLD_NEXT = 1;
    public static final int BUTTON_LAUNCH = 2;
    public static final int BUTTON_SCAN_HERE = 3;
    /** North, east, south, west. */
    public static final int BUTTON_NUDGE = 4;
    public static final int BUTTON_ROW = 16;

    public static final int TRAY_X = 9;
    public static final int TRAY_Y = 112;
    public static final int INVENTORY_X = 74;
    public static final int INVENTORY_Y = 144;

    private static final Identifier FIRST_SATELLITE_GATE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "first_satellite");
    private static final int REFRESH_TICKS = 20;
    private static final int PRESSES_PER_SECOND = 8;
    private static final int[][] NUDGE = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private final Container container;
    @Nullable
    private final GroundStationBlockEntity station;
    @Nullable
    private final ServerPlayer viewer;
    private final SuitRateLimit presses = new SuitRateLimit();
    private long refreshedAt;
    private boolean lookOnly;
    private int selected;
    @Nullable
    private SatelliteType lastTray;
    @Nullable
    private ResourceKey<Level> world;
    @Nullable
    private GroundStationViewPayload lastSent;

    /** Client constructor (menu type). */
    public GroundStationMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(1), null, null);
    }

    public GroundStationMenu(int containerId, Inventory playerInventory, GroundStationBlockEntity station,
            @Nullable ServerPlayer viewer) {
        this(containerId, playerInventory, station, station, viewer);
        refresh(true);
    }

    @SuppressWarnings("this-escape") // idiomatic Minecraft constructor wiring
    private GroundStationMenu(int containerId, Inventory playerInventory, Container container,
            @Nullable GroundStationBlockEntity station, @Nullable ServerPlayer viewer) {
        super(ModMenuTypes.GROUND_STATION.get(), containerId);
        this.container = container;
        this.station = station;
        this.viewer = viewer;
        this.addSlot(new TraySlot(this, container, 0, TRAY_X, TRAY_Y));
        this.addStandardInventorySlots(playerInventory, INVENTORY_X, INVENTORY_Y);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack raw = slot.getItem();
        ItemStack moved = raw.copy();
        boolean done = index == 0 ? this.moveItemStackTo(raw, 1, 37, true) : this.moveItemStackTo(raw, 0, 1, false);
        if (!done) {
            return ItemStack.EMPTY;
        }
        if (raw.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, raw);
        return moved;
    }

    @Override
    public void broadcastChanges() {
        if (this.viewer != null) {
            SatelliteType tray = SatelliteContent.typeOf(this.container.getItem(0));
            ServerLevel level = level();
            if (tray != this.lastTray
                    || level != null && Math.abs(now(level.getServer()) - this.refreshedAt) >= REFRESH_TICKS) {
                this.lastTray = tray;
                refresh(false);
            }
        }
        super.broadcastChanges();
    }

    // --- who may change things --------------------------------------------------------------------

    /** Client: what the server last answered, so the slot does not pretend to work. */
    public void setLookOnly(boolean lookOnly) {
        this.lookOnly = lookOnly;
    }

    private boolean mayChange() {
        ServerLevel level = level();
        return level == null || this.viewer == null ? !this.lookOnly : access(level, this.viewer).ready();
    }

    private SatelliteRules.Launch access(ServerLevel level, ServerPlayer player) {
        BlockPos pos = this.station.getBlockPos();
        return SatelliteRules.access(StationServices.mayUse(level, pos, player),
                level.dimension().equals(ModDimensions.STATION_LEVEL) || !ClaimChecks.isProtected(level, pos)
                        || ClaimChecks.mayInteract(player, level, pos));
    }

    // --- server: what this station can do --------------------------------------------------------

    /** The worlds this station works on for its viewer, in route-map order. */
    private List<ResourceKey<Level>> worlds(ServerLevel level) {
        ResourceKey<Level> here = level.dimension();
        if (!here.equals(ModDimensions.STATION_LEVEL)) {
            return level.dimensionType().hasCeiling() ? List.of() : List.of(here);
        }
        if (this.station == null || this.viewer == null
                || !GroundReach.controlRoom(level, this.station.getBlockPos())) {
            return List.of();
        }
        MinecraftServer server = level.getServer();
        List<ResourceKey<Level>> visited = new ArrayList<>();
        NerospaceVisits.visitedPlanets(server, this.viewer.getUUID())
                .forEach(planet -> visited.add(planet.dimension()));
        List<ResourceKey<Level>> out = new ArrayList<>();
        for (ResourceKey<Level> key : Destinations.all()) {
            if ((key.equals(Level.OVERWORLD) || visited.contains(key)) && !key.equals(here)
                    && server.getLevel(key) != null) {
                out.add(key);
            }
        }
        for (ResourceKey<Level> key : visited) {
            if (!out.contains(key) && !key.equals(here) && server.getLevel(key) != null
                    && out.size() < GroundStationViewPayload.MAX_WORLDS) {
                out.add(key);
            }
        }
        return out;
    }

    /** Keeps the picked world when it is still offered, else the first one. */
    private void pickWorld(List<ResourceKey<Level>> worlds) {
        if (this.world == null || !worlds.contains(this.world)) {
            this.world = worlds.isEmpty() ? null : worlds.get(0);
            this.selected = 0;
        }
    }

    @Nullable
    private ServerLevel level() {
        return this.station != null && this.station.getLevel() instanceof ServerLevel level ? level : null;
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private List<SatelliteRecord> owned(MinecraftServer server) {
        return this.world == null || this.viewer == null ? List.of() : SatelliteRegistry.get(server).ownedOver(
                this.viewer.getUUID(), SatelliteRegistry.dimId(this.world), now(server));
    }

    /** The picked satellite, if it is still up there and still the viewer's. */
    @Nullable
    private SatelliteRecord selection(List<SatelliteRecord> owned) {
        for (SatelliteRecord satellite : owned) {
            if (satellite.id() == this.selected) {
                return satellite;
            }
        }
        return null;
    }

    /** What a launch would do right now, and with which rocket. */
    private record Plan(SatelliteRules.Launch answer, SatelliteLift.Found pad, @Nullable SatelliteType type) {
    }

    private Plan plan(ServerLevel level, ServerPlayer player, List<SatelliteRecord> owned,
            @Nullable SatelliteRecord picked) {
        SatelliteType type = SatelliteContent.typeOf(this.container.getItem(0));
        SatelliteLift.Found pad = SatelliteLift.find(level, this.station.getBlockPos(), player);
        return new Plan(SatelliteRules.decide(access(level, player), NerospaceConfig.satellitesEnabled(),
                this.world != null, type != null, picked != null && picked.type() == type, owned.size(), NerospaceConfig.satellitesPerPlayer(),
                pad.answer()), pad, type);
    }

    private void refresh(boolean force) {
        ServerLevel level = level();
        ServerPlayer player = this.viewer;
        if (level == null || player == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        List<ResourceKey<Level>> worlds = worlds(level);
        pickWorld(worlds);
        List<SatelliteRecord> owned = owned(server);
        SatelliteRecord picked = selection(owned);
        this.selected = picked == null ? 0 : picked.id();
        Plan plan = plan(level, player, owned, picked);
        long now = now(server);
        this.refreshedAt = now;
        List<GroundStationViewPayload.Row> rows = new ArrayList<>();
        for (SatelliteRecord satellite : owned) {
            if (rows.size() < GroundStationViewPayload.MAX_ROWS) {
                rows.add(new GroundStationViewPayload.Row(satellite.id(), satellite.type().ordinal(),
                        SatelliteRules.minutesLeft(satellite.expiresAt(), now)));
            }
        }
        SatelliteType type = picked == null ? null : picked.type();
        int reason = !worlds.isEmpty() ? GroundStationViewPayload.REASON_NONE
                : level.dimension().equals(ModDimensions.STATION_LEVEL) ? GroundStationViewPayload.REASON_CONTROL_ROOM
                : GroundStationViewPayload.REASON_NO_SKY;
        GroundStationViewPayload view = new GroundStationViewPayload(this.containerId,
                worlds.stream().map(SatelliteRegistry::dimId).toList(), SatelliteRules.worldIndex(worlds, this.world), reason,
                List.copyOf(rows), this.selected, plan.answer().ordinal(), plan.pad().fuelNeeded(), plan.pad().fuel(),
                NerospaceConfig.satellitesPerPlayer(),
                type == SatelliteType.SURVEY ? Optional.of(survey(server, picked)) : Optional.empty(),
                type == SatelliteType.RELAY ? Optional.of(relay(server, player.getUUID())) : Optional.empty(),
                type == SatelliteType.WATCH ? Optional.of(watch(server, level)) : Optional.empty());
        if (force || !view.equals(this.lastSent)) {
            this.lastSent = view;
            ModNetwork.sendToPlayer(player, view);
        }
    }

    private static GroundStationViewPayload.Survey survey(MinecraftServer server, SatelliteRecord satellite) {
        SurveyStore store = SurveyStore.get(server);
        int radius = NerospaceConfig.surveyRadiusChunks();
        List<Integer> counts = new ArrayList<>(SurveyRules.area(radius));
        int known = 0;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int count = store.count(satellite.dim(), satellite.centreX() + dx, satellite.centreZ() + dz);
                counts.add(count);
                known += count == SurveyStore.UNKNOWN ? 0 : 1;
            }
        }
        return new GroundStationViewPayload.Survey(satellite.centreX(), satellite.centreZ(), radius, known,
                List.copyOf(counts));
    }

    private GroundStationViewPayload.Relay relay(MinecraftServer server, UUID owner) {
        String dim = SatelliteRegistry.dimId(this.world);
        ServerLevel target = server.getLevel(this.world);
        List<DishRecord> dishes = SatelliteRegistry.get(server).dishesOwnedBy(owner, dim);
        List<GroundStationViewPayload.Dish> rows = new ArrayList<>();
        int uplinks = 0;
        for (DishRecord dish : dishes) {
            uplinks += dish.uplink() ? 1 : 0;
            if (rows.size() >= GroundStationViewPayload.MAX_DISHES) {
                continue;
            }
            int loss = -1;
            for (DishRecord other : dishes) {
                if (other.uplink() != dish.uplink()) {
                    int link = SatelliteTicker.loss(dish.pos(), other.pos());
                    loss = link >= 0 && (loss < 0 || link < loss) ? link : loss;
                }
            }
            boolean loaded = target != null && target.hasChunk(dish.pos().getX() >> 4, dish.pos().getZ() >> 4);
            rows.add(new GroundStationViewPayload.Dish(dish.uplink(), loaded, dish.pos(), loss));
        }
        SatelliteTicker.RelayReadout last = SatelliteTicker.readout(dim, owner);
        return new GroundStationViewPayload.Relay(uplinks, dishes.size() - uplinks, clamp(last.sent()),
                clamp(last.received()), List.copyOf(rows));
    }

    private GroundStationViewPayload.Watch watch(MinecraftServer server, ServerLevel here) {
        ServerLevel target = server.getLevel(this.world);
        if (target == null || !MeteorEvents.isMeteorDimension(target.dimension())) {
            return new GroundStationViewPayload.Watch(-1, BlockPos.ZERO, -1, 0);
        }
        MeteorEventManager.Forecast next = MeteorEventManager.get(target).nextImpact();
        if (next == null) {
            return new GroundStationViewPayload.Watch(0, BlockPos.ZERO, -1, 0);
        }
        BlockPos from = this.station.getBlockPos();
        double dx = next.pos().getX() - from.getX();
        double dz = next.pos().getZ() - from.getZ();
        return new GroundStationViewPayload.Watch(Math.max(1, next.ticks() / 20), next.pos(),
                here == target ? (int) Math.sqrt(dx * dx + dz * dz) : -1, WatchRules.direction(dx, dz));
    }

    private static int clamp(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    // --- server: buttons -------------------------------------------------------------------------

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ServerLevel level = level();
        if (level == null || !(player instanceof ServerPlayer sp) || sp != this.viewer || !sp.isAlive()
                || sp.isSpectator() || !stillValid(sp) || !this.presses.allow((int) now(level.getServer()), PRESSES_PER_SECOND)) {
            return false;
        }
        boolean handled = press(level, sp, id);
        if (handled) {
            refresh(true);
        }
        return handled;
    }

    private boolean press(ServerLevel level, ServerPlayer player, int id) {
        MinecraftServer server = level.getServer();
        List<ResourceKey<Level>> worlds = worlds(level);
        pickWorld(worlds);
        List<SatelliteRecord> owned = owned(server);
        SatelliteRecord picked = selection(owned);
        if (id == BUTTON_WORLD_PREV || id == BUTTON_WORLD_NEXT) {
            if (worlds.size() < 2) {
                return false;
            }
            this.world = worlds.get(Math.floorMod(worlds.indexOf(this.world) + (id == BUTTON_WORLD_NEXT ? 1 : -1),
                    worlds.size()));
            this.selected = 0;
            return true;
        }
        if (id == BUTTON_LAUNCH) {
            return launch(level, player, owned, picked);
        }
        if (id >= BUTTON_ROW && id < BUTTON_ROW + Math.min(owned.size(), GroundStationViewPayload.MAX_ROWS)) {
            SatelliteRecord row = owned.get(id - BUTTON_ROW);
            this.selected = this.selected == row.id() ? 0 : row.id();
            if (this.selected != 0 && row.type() == SatelliteType.SURVEY) {
                shareSurvey(player, row);
            }
            return true;
        }
        if (picked == null || picked.type() != SatelliteType.SURVEY) {
            return false;
        }
        if (!access(level, player).ready()) {
            return true; // the refresh that follows shows the reason
        }
        if (id == BUTTON_SCAN_HERE) {
            int[] centre = centre(level, player);
            SatelliteRegistry.get(server).update(picked.centredOn(centre[0], centre[1]));
            return true;
        }
        if (id >= BUTTON_NUDGE && id < BUTTON_NUDGE + NUDGE.length) {
            int[] step = NUDGE[id - BUTTON_NUDGE];
            int far = NerospaceConfig.surveyRadiusChunks();
            SatelliteRegistry.get(server).update(picked.centredOn(
                    SurveyRules.clampChunk(picked.centreX() + step[0] * far),
                    SurveyRules.clampChunk(picked.centreZ() + step[1] * far)));
            return true;
        }
        return false;
    }

    private boolean launch(ServerLevel level, ServerPlayer player, List<SatelliteRecord> owned,
            @Nullable SatelliteRecord picked) {
        Plan plan = plan(level, player, owned, picked);
        if (!plan.answer().ready() || plan.type() == null) {
            return true; // the refresh that follows shows the reason
        }
        MinecraftServer server = level.getServer();
        SatelliteRegistry registry = SatelliteRegistry.get(server);
        long now = now(server);
        long expires = SatelliteRules.expiry(now, NerospaceConfig.satelliteLifetimeDays());
        boolean refuel = plan.answer() == SatelliteRules.Launch.READY_REFUEL;
        boolean flown = SatelliteLift.fly(level, plan.pad(), player, () -> {
            this.container.removeItem(0, 1);
            if (refuel) {
                registry.update(picked.refuelled(expires));
            } else {
                int[] centre = centre(level, player);
                registry.add(plan.type(), SatelliteRegistry.dimId(this.world), player.getUUID(), now, expires, centre[0],
                        centre[1]);
            }
        });
        if (flown) {
            ProgressionGates.open(server, player.getUUID(), FIRST_SATELLITE_GATE);
            SpaceDeeds.satelliteLaunched(player);
            ModNetwork.sendToPlayer(player, SatelliteNoticePayload.launched(plan.type(), refuel));
            NerospaceLinkEvents.satelliteLaunched(player.getUUID(), plan.type(), SatelliteRegistry.dimId(this.world),
                    refuel);
        }
        return true;
    }

    /** Where a survey starts: around this station, or from space around the viewer's own Cargo Pad on that world. */
    private int[] centre(ServerLevel level, ServerPlayer player) {
        if (level.dimension().equals(this.world)) {
            BlockPos pos = this.station.getBlockPos();
            return new int[] {pos.getX() >> 4, pos.getZ() >> 4};
        }
        String dim = SatelliteRegistry.dimId(this.world);
        for (PadRecord pad : RouteRegistry.get(level.getServer()).allPads()) {
            if (pad.dim().equals(dim) && pad.ownedBy(player.getUUID())) {
                return new int[] {pad.pos().getX() >> 4, pad.pos().getZ() >> 4};
            }
        }
        return new int[] {0, 0};
    }

    /** The owner's map learns what was counted while they were away. */
    private void shareSurvey(ServerPlayer player, SatelliteRecord satellite) {
        MapEvents.fireMeasured(player.getUUID(), NerospaceMapLayers.SURVEY_FIELD, this.world, satellite.centreX(),
                satellite.centreZ(), NerospaceConfig.surveyRadiusChunks());
    }

    /** Takes satellites only, and only from somebody who may change things here. */
    private static class TraySlot extends Slot {
        private final GroundStationMenu menu;

        TraySlot(GroundStationMenu menu, Container container, int slot, int x, int y) {
            //? if >=26.4 {
            super(container, slot, x, y, Slot.Section.CONTAINER);
            //?} else {
            /*super(container, slot, x, y);
            *///?}
            this.menu = menu;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SatelliteContent.typeOf(stack) != null && this.menu.mayChange();
        }

        @Override
        public boolean mayPickup(Player player) {
            return this.menu.mayChange();
        }
    }
}
