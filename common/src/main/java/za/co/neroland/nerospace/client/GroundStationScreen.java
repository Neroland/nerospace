package za.co.neroland.nerospace.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ui.Glyphs;
import za.co.neroland.nerospace.client.ui.PlanetAccents;
import za.co.neroland.nerospace.menu.GroundStationMenu;
import za.co.neroland.nerospace.network.GroundStationViewPayload;
import za.co.neroland.nerospace.rocket.Destinations;
import za.co.neroland.nerospace.satellite.SatelliteRules;
import za.co.neroland.nerospace.satellite.SatelliteType;
import za.co.neroland.nerospace.world.planet.Planets;

/**
 * The Ground Station screen: the world picker and the viewer's satellites on the left, what the picked satellite reports
 * on the right, the launch bay below. The panel is painted in code (no texture). It shows what the server sent
 * and its buttons only ask.
 */
public class GroundStationScreen extends TexturedContainerScreen<GroundStationMenu> {

    /** Never drawn: the panel is painted by {@link #drawPanel}. */
    private static final Identifier NO_TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/station_console.png");
    private static final int ACCENT = 0xFF7FD8F0;
    private static final int HULL = 0xFF0D1119;
    private static final int EDGE = 0xFF2B3A4C;
    private static final int WELL = 0xFF0A1018;
    private static final int VALUE = 0xFFB9C6D4;
    private static final int WARN = 0xFFF5C542;
    private static final int BAD = 0xFFF06060;
    private static final int UNKNOWN_CELL = 0xFF141C28;
    private static final int W = 310;
    private static final int H = 228;
    private static final int DETAIL_X = 124;
    private static final int DETAIL_W = 178;
    private static final int GRID_X = 126;
    private static final int GRID_Y = 30;
    private static final int GRID_MAX = 70;
    private static final int SIDE_X = 200;
    private static final int SIDE_W = 100;

    private record Tip(int x, int y, int w, int h, Component text) {
    }

    private final List<Tip> tips = new ArrayList<>();
    @Nullable
    private GroundStationViewPayload built;

    public GroundStationScreen(GroundStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, NO_TEXTURE, ACCENT, W, H);
        this.titleLabelX = 30;
        this.titleLabelY = 5;
        this.inventoryLabelY = 10_000;
    }

    @Nullable
    private GroundStationViewPayload view() {
        return ClientGroundStation.forContainer(this.menu.containerId);
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.nerospace.ground_station." + key, args);
    }

    private void click(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    // --- widgets ---------------------------------------------------------------------------------

    @Override
    protected void init() {
        super.init();
        rebuild();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (view() != this.built) {
            rebuild();
        }
    }

    @Override
    public void removed() {
        super.removed();
        ClientGroundStation.clear();
    }

    private void rebuild() {
        clearWidgets();
        GroundStationViewPayload view = view();
        this.built = view;
        this.menu.setLookOnly(view != null && launch(view).lookOnly());
        if (view == null) {
            return;
        }
        if (view.worlds().size() > 1) {
            icon(8, 18, Glyphs.Glyph.ARROW_L, tr("world.previous"), GroundStationMenu.BUTTON_WORLD_PREV);
            icon(106, 18, Glyphs.Glyph.ARROW_R, tr("world.next"), GroundStationMenu.BUTTON_WORLD_NEXT);
        }
        for (int i = 0; i < view.rows().size(); i++) {
            GroundStationViewPayload.Row row = view.rows().get(i);
            SatelliteType type = SatelliteType.byOrdinal(row.type());
            int id = GroundStationMenu.BUTTON_ROW + i;
            SpaceButton button = new SpaceButton(this.leftPos + 8, this.topPos + 33 + i * 12, 110, 11,
                    tr("row", shortName(type), time(row.minutesLeft())), type.accent(), b -> click(id));
            button.setSelected(row.id() == view.selected());
            button.setTooltip(Tooltip.create(tr(launch(view) == SatelliteRules.Launch.DISABLED ? "row.paused"
                    : "row.working", Component.translatable(type.nameKey()), time(row.minutesLeft()))));
            addRenderableWidget(button);
        }
        if (view.survey().isPresent()) {
            icon(SIDE_X + 44, 32, Glyphs.Glyph.CHEV_UP, tr("survey.north"), GroundStationMenu.BUTTON_NUDGE);
            icon(SIDE_X + 58, 45, Glyphs.Glyph.ARROW_R, tr("survey.east"), GroundStationMenu.BUTTON_NUDGE + 1);
            icon(SIDE_X + 44, 58, Glyphs.Glyph.CHEV_DOWN, tr("survey.south"), GroundStationMenu.BUTTON_NUDGE + 2);
            icon(SIDE_X + 30, 45, Glyphs.Glyph.ARROW_L, tr("survey.west"), GroundStationMenu.BUTTON_NUDGE + 3);
            SpaceButton here = new SpaceButton(this.leftPos + SIDE_X, this.topPos + 75, SIDE_W, 12, tr("survey.here"),
                    SatelliteType.SURVEY.accent(), b -> click(GroundStationMenu.BUTTON_SCAN_HERE));
            here.active = !launch(view).lookOnly();
            here.setTooltip(Tooltip.create(here.active ? tr("survey.here.tooltip") : launchText(view)));
            addRenderableWidget(here);
        }
        SatelliteRules.Launch launch = launch(view);
        SpaceButton go = new SpaceButton(this.leftPos + 31, this.topPos + 112, 60, 16,
                tr(launch == SatelliteRules.Launch.READY_REFUEL ? "refuel" : "launch"), ACCENT,
                b -> click(GroundStationMenu.BUTTON_LAUNCH));
        go.active = launch.ready();
        go.setTooltip(Tooltip.create(launchText(view)));
        addRenderableWidget(go);
    }

    private void icon(int x, int y, Glyphs.Glyph glyph, Component name, int id) {
        IconButton button = new IconButton(this.leftPos + x, this.topPos + y, 12, 12, glyph, name, ACCENT,
                b -> click(id));
        button.setTooltip(Tooltip.create(name));
        addRenderableWidget(button);
    }

    private static SatelliteRules.Launch launch(GroundStationViewPayload view) {
        return SatelliteRules.Launch.byOrdinal(view.launch());
    }

    private static Component launchText(GroundStationViewPayload view) {
        SatelliteRules.Launch launch = launch(view);
        return switch (launch) {
            case NOT_ENOUGH_FUEL -> Component.translatable(launch.key(), view.fuelNeeded(), view.fuel());
            case READY, READY_REFUEL -> Component.translatable(launch.key(), view.fuelNeeded());
            case NO_PAD -> Component.translatable(launch.key(), SatelliteRules.PAD_RANGE);
            case LIMIT -> Component.translatable(launch.key(), view.limit());
            default -> Component.translatable(launch.key());
        };
    }

    private static Component shortName(SatelliteType type) {
        return tr("type." + type.id());
    }

    private static Component time(int minutes) {
        return minutes >= 6_000 ? tr("time.long", minutes / 60) : minutes >= 60 ? tr("time.hours", minutes / 60, minutes % 60) : tr("time.minutes", minutes);
    }

    // --- drawing ---------------------------------------------------------------------------------

    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int l = this.leftPos;
        int t = this.topPos;
        g.fill(l, t, l + W, t + H, INK);
        g.fill(l + 1, t + 1, l + W - 1, t + H - 1, EDGE);
        g.fill(l + 2, t + 2, l + W - 2, t + H - 2, HULL);
        // Header: a strip of night sky with a satellite crossing it, over a horizon line.
        g.fill(l + 2, t + 2, l + W - 2, t + 15, 0xFF04070D);
        for (int i = 0; i < 26; i++) {
            int sx = l + 4 + (i * 71 + 13) % (W - 10);
            int sy = t + 3 + (i * 7 + 2) % 10;
            g.fill(sx, sy, sx + 1, sy + 1, (i % 3) == 0 ? 0xFFDDEBFF : 0xFF44566C);
        }
        int pass = (int) (System.currentTimeMillis() / 90L % (W - 20));
        int height = t + 12 - (int) Math.round(8.0D * Math.sin(Math.PI * pass / (W - 20)));
        g.fill(l + 6 + pass, height, l + 10 + pass, height + 1, 0xFF9DB4C8);
        g.fill(l + 7 + pass, height, l + 9 + pass, height + 2, 0xFFFFFFFF);
        g.fill(l + 2, t + 15, l + W - 2, t + 16, ACCENT);
        // A small dish on the horizon, in front of the title.
        g.fill(l + 9, t + 5, l + 11, t + 11, VALUE);
        g.fill(l + 11, t + 7, l + 13, t + 13, VALUE);
        g.fill(l + 13, t + 9, l + 19, t + 14, VALUE);
        g.fill(l + 14, t + 6, l + 16, t + 8, ACCENT);
        g.fill(l + 17, t + 4, l + 18, t + 6, ACCENT);

        well(g, 7, 17, 112, 14);
        well(g, 7, 32, 112, 74);
        well(g, DETAIL_X - 1, 17, DETAIL_W + 2, 89);
        well(g, 7, 109, W - 14, 22);
        slot(g, GroundStationMenu.TRAY_X, GroundStationMenu.TRAY_Y, ACCENT);
        for (int row = 0; row < 4; row++) {
            int y = GroundStationMenu.INVENTORY_Y + (row == 3 ? 58 : row * 18);
            for (int col = 0; col < 9; col++) {
                slot(g, GroundStationMenu.INVENTORY_X + col * 18, y, EDGE);
            }
        }
    }

    private void well(GuiGraphicsExtractor g, int dx, int dy, int w, int h) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x, y, x + w, y + h, EDGE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, WELL);
    }

    private void slot(GuiGraphicsExtractor g, int dx, int dy, int edge) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x - 1, y - 1, x + 17, y + 17, edge);
        g.fill(x, y, x + 16, y + 16, TROUGH);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        this.tips.clear();
        super.extractContents(g, mouseX, mouseY, partialTick);
        int mx = mouseX - this.leftPos;
        int my = mouseY - this.topPos;
        for (Tip tip : this.tips) {
            if (mx >= tip.x && mx < tip.x + tip.w && my >= tip.y && my < tip.y + tip.h) {
                g.setTooltipForNextFrame(this.font.split(tip.text, 200), mouseX, mouseY);
                return;
            }
        }
    }

    /** Text cut to {@code width}; the whole of it is in a hover tooltip when it was cut. */
    private void fitted(GuiGraphicsExtractor g, Component text, int dx, int dy, int width, int colour) {
        Component shown = SpaceButton.fit(this.font, text, width);
        label(g, shown, dx, dy, colour);
        if (shown != text) {
            this.tips.add(new Tip(dx, dy, width, 9, text));
        }
    }

    /** Text over at most {@code lines} lines; the whole of it is in a hover tooltip when it did not fit. */
    private void wrapped(GuiGraphicsExtractor g, Component text, int dx, int dy, int width, int lines, int colour) {
        List<FormattedCharSequence> split = this.font.split(text, width);
        for (int i = 0; i < Math.min(lines, split.size()); i++) {
            g.text(this.font, split.get(i), this.leftPos + dx, this.topPos + dy + i * 10, colour, false);
        }
        if (split.size() > lines) {
            this.tips.add(new Tip(dx, dy, width, lines * 10, text));
        }
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        GroundStationViewPayload view = view();
        if (view == null) {
            fitted(g, tr("syncing"), 11, 20, 104, SUBTLE);
            return;
        }
        drawWorld(g, view);
        if (view.survey().isPresent()) {
            drawSurvey(g, view.survey().get(), view);
        } else if (view.relay().isPresent()) {
            drawRelay(g, view.relay().get());
        } else if (view.watch().isPresent()) {
            drawWatch(g, view.watch().get());
        } else {
            String hint = view.reason() == GroundStationViewPayload.REASON_CONTROL_ROOM ? "hint.control_room"
                    : view.reason() == GroundStationViewPayload.REASON_NO_SKY ? "hint.no_sky"
                    : view.rows().isEmpty() ? "hint.empty" : "hint.pick";
            wrapped(g, tr(hint), DETAIL_X + 3, 21, DETAIL_W - 6, 8, view.reason() == 0 ? SUBTLE : WARN);
        }
        SatelliteRules.Launch launch = launch(view);
        wrapped(g, launchText(view), 96, 111, W - 106, 2, launch.ready() ? VALUE
                : launch == SatelliteRules.Launch.NO_SATELLITE ? SUBTLE : WARN);
    }

    private void drawWorld(GuiGraphicsExtractor g, GroundStationViewPayload view) {
        if (view.worlds().isEmpty()) {
            fitted(g, tr("world.none"), 11, 20, 104, WARN);
            return;
        }
        ResourceKey<Level> key = world(view);
        Component name = key == null ? Component.empty() : key.equals(Level.OVERWORLD) ? tr("world.overworld")
                : Planets.get(key) != null ? Destinations.displayName(key) : Component.literal(key.identifier().getPath());
        Component shown = SpaceButton.fit(this.font, name, 82);
        labelCentered(g, shown, 21, 84, 20, PlanetAccents.of(key));
        if (shown != name) {
            this.tips.add(new Tip(21, 18, 84, 12, name));
        }
    }

    @Nullable
    private static ResourceKey<Level> world(GroundStationViewPayload view) {
        if (view.world() < 0 || view.world() >= view.worlds().size()) {
            return null;
        }
        Identifier id = Identifier.tryParse(view.worlds().get(view.world()));
        return id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
    }

    private void drawSurvey(GuiGraphicsExtractor g, GroundStationViewPayload.Survey survey,
            GroundStationViewPayload view) {
        fitted(g, tr("survey.title"), GRID_X, 20, DETAIL_W - 4, SatelliteType.SURVEY.accent());
        int side = 2 * survey.radius() + 1;
        int cell = Math.max(2, GRID_MAX / side);
        int most = 1;
        for (int count : survey.counts()) {
            most = Math.max(most, count);
        }
        int x0 = this.leftPos + GRID_X;
        int y0 = this.topPos + GRID_Y;
        g.fill(x0 - 1, y0 - 1, x0 + side * cell + 1, y0 + side * cell + 1, INK);
        for (int i = 0; i < survey.counts().size(); i++) {
            int x = x0 + i % side * cell;
            int y = y0 + i / side * cell;
            g.fill(x, y, x + cell, y + cell, heat(survey.counts().get(i), most));
        }
        // The centre, and the chunk the player stands in when it is on the grid.
        frame(g, x0 + survey.radius() * cell, y0 + survey.radius() * cell, cell, ACCENT);
        if (this.minecraft != null && this.minecraft.player != null
                && this.minecraft.player.level().dimension().equals(world(view))) {
            int px = (this.minecraft.player.getBlockX() >> 4) - survey.centreX() + survey.radius();
            int pz = (this.minecraft.player.getBlockZ() >> 4) - survey.centreZ() + survey.radius();
            if (px >= 0 && px < side && pz >= 0 && pz < side) {
                frame(g, x0 + px * cell, y0 + pz * cell, cell, 0xFFFFFFFF);
            }
        }
        int percent = survey.known() * 100 / Math.max(1, side * side);
        fitted(g, tr("survey.progress", percent), SIDE_X, 92, SIDE_W, VALUE);
        this.tips.add(new Tip(SIDE_X, 90, SIDE_W, 12, tr("survey.progress.tooltip", survey.known(), side * side)));
        for (int i = 0; i < survey.counts().size(); i++) {
            int dx = i % side * cell;
            int dy = i / side * cell;
            if (gaugeHovered(GRID_X + dx + 1, GRID_Y + dy + 1, cell - 2, cell - 2)) {
                int cx = survey.centreX() - survey.radius() + i % side;
                int cz = survey.centreZ() - survey.radius() + i / side;
                int count = survey.counts().get(i);
                this.tips.add(new Tip(GRID_X + dx, GRID_Y + dy, cell, cell, count < 0
                        ? tr("survey.cell.unknown", cx * 16 + 8, cz * 16 + 8)
                        : tr("survey.cell", count, cx * 16 + 8, cz * 16 + 8)));
                break;
            }
        }
    }

    private static void frame(GuiGraphicsExtractor g, int x, int y, int size, int colour) {
        if (size < 4) {
            g.fill(x, y, x + size, y + size, colour);
            return;
        }
        g.fill(x, y, x + size, y + 1, colour);
        g.fill(x, y + size - 1, x + size, y + size, colour);
        g.fill(x, y, x + 1, y + size, colour);
        g.fill(x + size - 1, y, x + size, y + size, colour);
    }

    /** From deep blue (nothing) through amber to near white (the richest chunk in view). */
    private static int heat(int count, int most) {
        if (count < 0) {
            return UNKNOWN_CELL;
        }
        double f = Math.sqrt(count / (double) most);
        int r = (int) (28 + f * 227);
        int gr = (int) (38 + f * f * 200);
        int b = (int) (66 - 40 * f + 130 * f * f * f * f);
        return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, gr) << 8 | Math.max(0, Math.min(255, b));
    }

    private void drawRelay(GuiGraphicsExtractor g, GroundStationViewPayload.Relay relay) {
        int x = DETAIL_X + 3;
        int w = DETAIL_W - 6;
        fitted(g, tr("relay.count", relay.uplinks(), relay.receivers()), x, 20, w, SatelliteType.RELAY.accent());
        if (relay.uplinks() == 0 || relay.receivers() == 0) {
            wrapped(g, tr("relay.none"), x, 32, w, 7, SUBTLE);
            return;
        }
        fitted(g, tr("relay.flow", GaugeMath.grouped(relay.sent()), GaugeMath.grouped(relay.received())), x, 30, w,
                VALUE);
        for (int i = 0; i < relay.dishes().size(); i++) {
            GroundStationViewPayload.Dish dish = relay.dishes().get(i);
            int y = 42 + i * 9;
            Component place = tr(dish.uplink() ? "relay.uplink" : "relay.receiver", dish.pos().getX(),
                    dish.pos().getY(), dish.pos().getZ());
            Glyphs.draw(g, dish.uplink() ? Glyphs.Glyph.CHEV_UP : Glyphs.Glyph.CHEV_DOWN, this.leftPos + x,
                    this.topPos + y, dish.loaded() ? SatelliteType.RELAY.accent() : SUBTLE);
            Component state = dish.loss() < 0 ? tr("relay.far") : !dish.loaded() ? tr("relay.asleep")
                    : tr("relay.loss", dish.loss());
            int right = this.font.width(state);
            label(g, state, x + w - right, y, dish.loss() < 0 ? BAD : dish.loaded() ? VALUE : SUBTLE);
            label(g, SpaceButton.fit(this.font, tr("relay.place", dish.pos().getX(), dish.pos().getZ()), w - right - 13),
                    x + 10, y, dish.loaded() ? VALUE : SUBTLE);
            this.tips.add(new Tip(x, y, w, 9, dish.loss() < 0 ? tr("relay.far.tooltip", place)
                    : !dish.loaded() ? tr("relay.asleep.tooltip", place) : tr("relay.loss.tooltip", place, dish.loss())));
        }
    }

    private void drawWatch(GuiGraphicsExtractor g, GroundStationViewPayload.Watch watch) {
        int x = DETAIL_X + 3;
        int w = DETAIL_W - 6;
        fitted(g, tr("watch.title"), x, 20, w, SatelliteType.WATCH.accent());
        if (watch.seconds() <= 0) {
            wrapped(g, tr(watch.seconds() < 0 ? "watch.never" : "watch.clear"), x, 34, w, 7, SUBTLE);
            return;
        }
        fitted(g, tr("watch.time", watch.seconds() / 60, String.format(java.util.Locale.ROOT, "%02d",
                watch.seconds() % 60)), x, 34, w, watch.seconds() <= 30 ? BAD : WARN);
        fitted(g, tr("watch.place", watch.pos().getX(), watch.pos().getZ()), x, 48, w, VALUE);
        if (watch.distance() >= 0) {
            fitted(g, tr("watch.distance", watch.distance(),
                    Component.translatable("direction.nerospace." + Math.floorMod(watch.direction(), 8))), x, 60, w,
                    VALUE);
        }
    }
}
