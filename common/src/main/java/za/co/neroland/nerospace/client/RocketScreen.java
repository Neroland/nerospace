package za.co.neroland.nerospace.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.api.PlanetTraits;
import za.co.neroland.nerospace.client.ui.DestinationPanel;
import za.co.neroland.nerospace.client.ui.Glyphs;
import za.co.neroland.nerospace.client.ui.LandingPicker;
import za.co.neroland.nerospace.client.ui.PendingSelection;
import za.co.neroland.nerospace.client.ui.PlanetAccents;
import za.co.neroland.nerospace.client.ui.PlanetCardData;
import za.co.neroland.nerospace.client.ui.PlanetCardFocus;
import za.co.neroland.nerospace.client.ui.RocketConsoleLayout;
import za.co.neroland.nerospace.client.ui.SolarSystemLayout;
import za.co.neroland.nerospace.rocket.Crew;
import za.co.neroland.nerospace.rocket.DestinationSelection;
import za.co.neroland.nerospace.rocket.DestinationTrace;
import za.co.neroland.nerospace.rocket.Destinations;
import za.co.neroland.nerospace.rocket.DockSelection;
import za.co.neroland.nerospace.rocket.GearRequirements;
import za.co.neroland.nerospace.rocket.PackingList;
import za.co.neroland.nerospace.rocket.PadSelection;
import za.co.neroland.nerospace.rocket.RocketEntity;
import za.co.neroland.nerospace.rocket.RocketMenu;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitView;
import za.co.neroland.nerospace.world.OxygenManager;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.Planets;
import za.co.neroland.nerospace.world.planet.WeatherEvent;
import za.co.neroland.nerospace.world.planet.solar.ExtraHazards;

/**
 * The in-rocket flight console ({@link RocketConsoleLayout}): a header with the tier and crew line; a static
 * solar-system map (sun, orbit rings, moons round their parents, a selection reticle and name tag, a course line,
 * dimmed locked worlds) beside the destination card ({@link DestinationPanel}); and a bottom row with the systems
 * well (gauges and the fuel intake), the player inventory and the launch well (status, Launch, Take seat).
 *
 * <p>Procedural (no PNG). The player is NOT aboard when the console opens: Take seat boards them (as crew, or as the
 * pilot of an empty hull) and keeps the console open; pressing Launch on an empty rocket boards the presser as pilot
 * and lifts off. Clicking a world sets the course; the wheel over the map and the arrow keys step through the
 * selectable worlds in map order; Enter launches when ready.</p>
 */
public class RocketScreen extends TexturedContainerScreen<RocketMenu> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/rocket.png");
    private static final Identifier SUN =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/planet/sun.png");
    private static final int ACCENT = 0xFFE0506A; // rocket red
    private static final int FUEL = 0xFFF0703C;   // fuel orange-red
    private static final int O2 = 0xFF3CC8E6;     // oxygen cyan
    private static final int POWER = 0xFFF5C542;  // power amber
    private static final int GOOD = 0xFF54D46A;   // ready green
    private static final int WARN = 0xFFF0A83C;
    private static final int HULL = 0xFF0D1119;
    private static final int WELL = 0xFF0A1018;
    private static final int HEADER = 0xFF14283C;
    private static final int SPACE = 0xFF05080F;
    private static final int ORBIT = 0xFF111C2A;
    private static final int MOON_ORBIT = 0xFF22344A;
    private static final int COUNTER = 0xFF5E7186;
    private static final int LOCK_TINT = 0xFF5C626C;
    private static final int GATE_RING = 0xFF582D70;
    private static final int PREVIEW_RING = 0xFF4A5868;
    private static final int CREW_TEXT = 0xFFBFEFFF;
    private static final int[] STAR_COLOURS = { 0xFF2A3848, 0xFF3E5068, 0xFF55708C, 0xFF8FA8C4 };
    /** 90 static stars, packed {@code x, y, colour} (map-relative). */
    private static final int[] STARS = stars();

    private static final int W = RocketConsoleLayout.W;

    /** What a map body is this frame, in priority order (design spec 5.4). */
    private enum Body { HERE, SELECTED, GATE, PREVIEW, TIER, RANGE, AVAILABLE }

    private SpaceButton launchButton;
    /** 2.1: the viewer takes a seat (crew, or pilot of an empty hull) without launching. */
    private SpaceButton seatButton;
    /** The seat state and crew count the seat button's label and tooltip were last made for. */
    @Nullable
    private Crew.SeatAnswer seatShown;
    private int seatCrewShown = -1;
    /** The status key the inactive Launch button's tooltip was last made for (null = no tooltip set). */
    @Nullable
    private String launchTipFor;
    private SpaceButton stationButton;
    private SpaceButton padButton;
    /** The full "Dock at" / "Land at" sentences the two landing buttons' tooltips were last made for. */
    @Nullable
    private String stationTipFor;
    @Nullable
    private String padTipFor;
    /** The 2.0 cyclers, kept beside the rows (same ids, same behaviour). */
    private SpaceButton stationCycleButton;
    private SpaceButton padCycleButton;
    /** The "Dock at" / "Land at" list; {@link #pickerDock} says which one is open. */
    private final LandingPicker picker = new LandingPicker();
    private final GaugeMath.RateWindow fuelWindow = new GaugeMath.RateWindow();
    private final GaugeMath.RateWindow oxygenWindow = new GaugeMath.RateWindow();
    private final GaugeMath.RateWindow powerWindow = new GaugeMath.RateWindow();
    private boolean pickerDock;
    /** Optimistic dock / pad picks ({@link DockSelection#encode} / {@link PadSelection#encode} values). */
    private final PendingSelection dockPending = new PendingSelection();
    private final PendingSelection padPending = new PendingSelection();
    /** The two tabs over the card's list, and whether "Bring" is the open one. */
    private SpaceButton needsTab;
    private SpaceButton bringTab;
    private boolean bringOpen;
    /** One focusable, narrated stand-in over the destination card (keyboard and narrator users). */
    private PlanetCardFocus cardFocus;

    /** The optimistic highlight: a click shows at once, the synced index settles it. */
    private final PendingSelection pending = new PendingSelection();
    /** A brief notice ("can't select: …", "Needs a Tier 4 rocket") and when it expires. */
    @Nullable
    private Component status;
    private long statusUntil;
    private int mouseX;
    private int mouseY;
    /** Locked destinations a station Observatory reveals this frame (dotted on the map, previewable in the card). */
    private final List<Integer> revealed = new ArrayList<>();
    /** A revealed locked destination the player clicked to preview in the card, or −1. */
    private int previewIndex = -1;

    public RocketScreen(RocketMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, TEXTURE, ACCENT, W,
                RocketConsoleLayout.height(RocketMenu.mainRows(playerInventory)));
        this.titleLabelY = -100;        // header drawn manually in extractForeground
        this.inventoryLabelY = 10_000;  // hide the redundant inventory label
    }

    @Override
    protected void init() {
        super.init();
        // "Dock at" (Orbital Station) and "Land at" (every other destination) share one row in the card: the
        // labelled button opens the list, the small » beside it is the 2.0 cycler (same button ids, same behaviour).
        int[] land = RocketConsoleLayout.LAND_BUTTON;
        int[] cycle = RocketConsoleLayout.CYCLE_BUTTON;
        this.stationButton = new SpaceButton(this.leftPos + land[0], this.topPos + land[1], land[2], land[3],
                Component.empty(), ACCENT, b -> openPicker(true));
        this.stationButton.setLeftIcon(Glyphs.Glyph.DOCK);
        this.addRenderableWidget(this.stationButton);
        this.padButton = new SpaceButton(this.leftPos + land[0], this.topPos + land[1], land[2], land[3],
                Component.empty(), O2, b -> openPicker(false));
        this.padButton.setLeftIcon(Glyphs.Glyph.PAD);
        this.addRenderableWidget(this.padButton);
        this.stationCycleButton = new SpaceButton(this.leftPos + cycle[0], this.topPos + cycle[1], cycle[2], cycle[3],
                Component.literal("»"), ACCENT, b -> sendButton(RocketMenu.BUTTON_CYCLE_STATION));
        this.addRenderableWidget(this.stationCycleButton);
        this.padCycleButton = new SpaceButton(this.leftPos + cycle[0], this.topPos + cycle[1], cycle[2], cycle[3],
                Component.literal("»"), O2, b -> sendButton(RocketMenu.BUTTON_CYCLE_PAD));
        this.addRenderableWidget(this.padCycleButton);
        this.padCycleButton.setTooltip(Tooltip.create(Component.translatable("gui.nerospace.picker.cycle")));
        // Client hint only: "New Station" is skipped without a charter; the server re-checks.
        this.stationCycleButton.setTooltip(Tooltip.create(hasCharter()
                ? Component.translatable("gui.nerospace.picker.cycle")
                : Component.translatable("item.nerospace.station_charter.needed")));
        this.stationTipFor = null;
        this.padTipFor = null;
        this.picker.close();

        int[] launch = RocketConsoleLayout.LAUNCH_BUTTON;
        this.launchButton = new SpaceButton(this.leftPos + launch[0], this.topPos + launch[1], launch[2], launch[3],
                Component.translatable("gui.nerospace.rocket.launch"), ACCENT, b -> sendButton(RocketMenu.BUTTON_LAUNCH));
        this.addRenderableWidget(this.launchButton);
        this.launchTipFor = null;
        int[] seat = RocketConsoleLayout.SEAT_BUTTON;
        this.seatButton = new SpaceButton(this.leftPos + seat[0], this.topPos + seat[1], seat[2], seat[3],
                Component.translatable("gui.nerospace.rocket.take_seat"), O2,
                b -> sendButton(RocketMenu.BUTTON_TAKE_SEAT));
        this.addRenderableWidget(this.seatButton);
        this.seatShown = null;
        this.seatCrewShown = -1;

        int[] needs = RocketConsoleLayout.TAB_NEEDS;
        this.needsTab = new SpaceButton(this.leftPos + needs[0], this.topPos + needs[1], needs[2], needs[3],
                Component.empty(), ACCENT, b -> this.bringOpen = false);
        this.needsTab.setTooltip(Tooltip.create(Component.translatable("gui.nerospace.rocket.tab.needs.tooltip")));
        this.addRenderableWidget(this.needsTab);
        int[] bring = RocketConsoleLayout.TAB_BRING;
        this.bringTab = new SpaceButton(this.leftPos + bring[0], this.topPos + bring[1], bring[2], bring[3],
                Component.empty(), O2, b -> this.bringOpen = true);
        this.bringTab.setTooltip(Tooltip.create(Component.translatable("gui.nerospace.rocket.tab.bring.tooltip")));
        this.addRenderableWidget(this.bringTab);

        // Added last: a mouse click on a landing button reaches the button first (see mouseClicked).
        int[] card = RocketConsoleLayout.CARD;
        this.cardFocus = new PlanetCardFocus(this.leftPos + card[0], this.topPos + card[1], card[2], card[3], b -> {
        });
        this.addRenderableWidget(this.cardFocus);
    }

    // --- Procedural hull -----------------------------------------------------

    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int l = this.leftPos;
        int t = this.topPos;
        int h = this.imageHeight; // grows with extra modded inventory rows
        g.fill(l - 2, t - 2, l + W + 2, t + h + 2, INK);     // outer rim
        g.fill(l, t, l + W, t + h, HULL);                    // hull body
        fill(g, RocketConsoleLayout.HEADER, HEADER);
        fill(g, RocketConsoleLayout.HEADER_RULE, ACCENT);
        well(g, RocketConsoleLayout.MAP, SPACE);
        well(g, RocketConsoleLayout.CARD, WELL);
        well(g, RocketConsoleLayout.SYSTEMS, WELL);
        well(g, RocketConsoleLayout.LAUNCH, WELL);
        drawMapBackdrop(g);
        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            if (i == 0) {
                fuelSlotWell(g, slot.x, slot.y);
            } else {
                slotWell(g, slot.x, slot.y);
            }
        }
        rivet(g, l + 3, t + 3);
        rivet(g, l + W - 5, t + 3);
        rivet(g, l + 3, t + h - 5);
        rivet(g, l + W - 5, t + h - 5);
    }

    private void fill(GuiGraphicsExtractor g, int[] r, int colour) {
        g.fill(this.leftPos + r[0], this.topPos + r[1], this.leftPos + r[0] + r[2], this.topPos + r[1] + r[3], colour);
    }

    private void well(GuiGraphicsExtractor g, int[] r, int colour) {
        int x = this.leftPos + r[0];
        int y = this.topPos + r[1];
        g.fill(x - 1, y - 1, x + r[2] + 1, y + r[3] + 1, INK);
        g.fill(x, y, x + r[2], y + r[3], colour);
    }

    private void rivet(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, 0xFF35506A);
    }

    // --- Live readouts -------------------------------------------------------

    @Override
    public void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.extractContents(extractor, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        DestinationPanel.Ink ink = new DestinationPanel.Ink(g, this.font, this.leftPos, this.topPos, this.mouseX,
                this.mouseY);
        rebuildRevealed();
        int synced = this.menu.getDestinationIndex();
        if (this.pending.reconcile(synced, this.menu.getLastOutcomeCode(), now) == PendingSelection.Result.REFUSED) {
            showStatus(refusalReason(this.pending.refusal(), synced), now);
        }
        int selected = this.pending.shown(synced);
        if (this.previewIndex >= 0 && !this.revealed.contains(this.previewIndex)) {
            this.previewIndex = -1;
        }
        boolean listOpen = this.picker.isOpen();

        drawHeader(ink);
        drawMap(ink, selected, listOpen);
        boolean previewShown = this.previewIndex >= 0;
        drawCard(ink, selected, previewShown, listOpen);
        landingRow(selected, previewShown, now);
        listOpen = this.picker.isOpen(); // closed above when the destination changed under it
        drawSystems(g, ink);
        drawLaunch(ink, now);

        if (listOpen) {
            this.picker.setEntries(this.pickerDock ? LandingLists.docks(hasCharter())
                    : LandingLists.pads(Destinations.byIndex(shownSelection())));
            this.picker.draw(g, this.font, this.mouseX, this.mouseY, this.pickerDock ? shownDock() : shownPad(), ACCENT);
        }
        if (this.status != null && now < this.statusUntil) {
            drawNotice(g, this.status);
        }
        List<Component> tip = ink.tooltip();
        if (tip != null && !listOpen) {
            g.setComponentTooltipForNextFrame(this.font, tip, this.mouseX, this.mouseY);
        }
    }

    /** Header: rocket glyph, title, and the crew line right-aligned in whatever width the title leaves. */
    private void drawHeader(DestinationPanel.Ink ink) {
        int y = RocketConsoleLayout.TEXT_Y;
        Glyphs.draw(ink.g, Glyphs.Glyph.ROCKET, this.leftPos + RocketConsoleLayout.GLYPH_X, this.topPos + y, ACCENT);
        int titleW = ink.fit(Component.translatable("gui.nerospace.rocket.title", this.menu.getTier().level()),
                RocketConsoleLayout.TITLE_X, y, RocketConsoleLayout.TITLE_MAX, TITLE, false);
        // 2.1 crew: players aboard of the seats, and how many seats the onboard oxygen covers for this flight.
        int crew = this.menu.getCrew();
        int seats = this.menu.getMaxCrew();
        int oxygenFor = this.menu.getOxygenFor();
        int avail = RocketConsoleLayout.CREW_RIGHT
                - (RocketConsoleLayout.TITLE_X + titleW + RocketConsoleLayout.CREW_GAP);
        Component full = Component.translatable("gui.nerospace.rocket.crew_line", crew, seats, oxygenFor);
        Component shortLine = Component.translatable("gui.nerospace.rocket.crew_short", crew, seats, oxygenFor);
        Component shown = ink.width(full) <= avail ? full
                : ink.width(shortLine) <= avail ? shortLine : ink.cut(shortLine, Math.max(0, avail));
        ink.text(shown, RocketConsoleLayout.CREW_RIGHT - ink.width(shown), y,
                this.menu.isOxygenShort() ? WARN : CREW_TEXT, false);
        int[] hover = RocketConsoleLayout.CREW_HOVER;
        if (ink.hovered(hover[0], hover[1], hover[2], hover[3])) {
            List<Component> lines = new ArrayList<>();
            for (String line : Component.translatable("gui.nerospace.rocket.crew.tooltip", crew, seats, oxygenFor)
                    .getString().split("\n")) {
                lines.add(Component.literal(line));
            }
            ink.tooltip(lines);
        }
    }

    // --- Solar-system map ----------------------------------------------------

    private static int[] stars() {
        int[] out = new int[90 * 3];
        for (int i = 0; i < 90; i++) {
            int h = i * 0x9E3779B1 + 0x7F4A7C15;
            h ^= h >>> 15;
            h *= 0x85EBCA6B;
            h ^= h >>> 13;
            h *= 0xC2B2AE35;
            h ^= h >>> 16;
            h &= 0x7FFFFFFF;
            out[i * 3] = 2 + h % (SolarSystemLayout.MAP_W - 4);
            out[i * 3 + 1] = 2 + (h >> 10) % (SolarSystemLayout.MAP_H - 4);
            out[i * 3 + 2] = STAR_COLOURS[(h >> 20) % 4];
        }
        return out;
    }

    /** Stars, planet orbits (the selected world's ring in its accent) and moon orbits: under everything else. */
    private void drawMapBackdrop(GuiGraphicsExtractor g) {
        int ox = this.leftPos + RocketConsoleLayout.MAP[0];
        int oy = this.topPos + RocketConsoleLayout.MAP[1];
        for (int i = 0; i < STARS.length; i += 3) {
            g.fill(ox + STARS[i], oy + STARS[i + 1], ox + STARS[i] + 1, oy + STARS[i + 1] + 1, STARS[i + 2]);
        }
        int selected = shownSelection();
        SolarSystemLayout.Node selNode = SolarSystemLayout.byIndex(selected);
        int selRing = selNode == null ? -1 : SolarSystemLayout.ringOf(selNode);
        int selColour = DestinationPanel.mix(SPACE, PlanetAccents.of(Destinations.byIndex(selected)), 0.5F);
        for (int ring = 0; ring < SolarSystemLayout.RINGS; ring++) {
            int colour = ring == selRing ? selColour : ORBIT;
            int[] px = SolarSystemLayout.ringPixels(ring);
            for (int i = 0; i < px.length; i += 2) {
                g.fill(ox + px[i], oy + px[i + 1], ox + px[i] + 1, oy + px[i + 1] + 1, colour);
            }
        }
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            if (!node.moon()) {
                continue;
            }
            int[] px = SolarSystemLayout.moonOrbitPixels(node);
            for (int i = 0; i < px.length; i += 2) {
                g.fill(ox + px[i], oy + px[i + 1], ox + px[i] + 1, oy + px[i + 1] + 1, MOON_ORBIT);
            }
        }
    }

    private void drawMap(DestinationPanel.Ink ink, int selected, boolean listOpen) {
        GuiGraphicsExtractor g = ink.g;
        int[] map = RocketConsoleLayout.MAP;
        int ox = this.leftPos + map[0];
        int oy = this.topPos + map[1];
        int mask = this.menu.getDestinationMask();
        int gate = this.menu.getGateMask();
        int here = hereIndex();
        int tier = this.menu.getTier().level();

        // Course line from the world the player is on to the selection, marching every 8 game ticks.
        if (here >= 0 && selected >= 0 && here != selected) {
            int phase = (int) ((gameTick() / 8L) & 1L);
            int dim = DestinationPanel.mix(SPACE, ACCENT, 0.55F);
            int[] dots = SolarSystemLayout.courseDots(here, selected);
            for (int i = 0; i < dots.length; i += 3) {
                int c = (dots[i + 2] ^ phase) == 0 ? ACCENT : dim;
                g.fill(ox + dots[i], oy + dots[i + 1], ox + dots[i] + 1, oy + dots[i + 1] + 1, c);
            }
        }

        DestinationPanel.icon(g, SUN, DestinationPanel.SUN_TEXTURE, ox + SolarSystemLayout.CX - 12,
                oy + SolarSystemLayout.CY - 12, 24, 0xFFFFFFFF);

        int hover = listOpen ? -1 : SolarSystemLayout.hit(this.mouseX - ox, this.mouseY - oy);
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            int[] c = SolarSystemLayout.position(node);
            int s = node.size();
            Body state = bodyState(node.index(), mask, gate, here, selected, tier);
            boolean locked = state == Body.GATE || state == Body.PREVIEW || state == Body.TIER || state == Body.RANGE;
            DestinationPanel.icon(g, DestinationPanel.iconTexture(node.icon()), DestinationPanel.ICON_TEXTURE,
                    ox + c[0] - s / 2, oy + c[1] - s / 2, s, locked ? LOCK_TINT : 0xFFFFFFFF);
        }
        for (SolarSystemLayout.Node node : SolarSystemLayout.nodes()) {
            Body state = bodyState(node.index(), mask, gate, here, selected, tier);
            if (state == Body.GATE || state == Body.PREVIEW) {
                int[] c = SolarSystemLayout.position(node);
                dottedRing(g, ox + c[0], oy + c[1], node.size() / 2 + 2, state == Body.GATE ? GATE_RING : PREVIEW_RING);
            }
        }
        SolarSystemLayout.Node hereNode = here >= 0 ? SolarSystemLayout.byIndex(here) : null;
        if (hereNode != null && bodyState(here, mask, gate, here, selected, tier) == Body.HERE) {
            int[] c = SolarSystemLayout.position(hereNode);
            int x = ox + c[0];
            int ty = oy + c[1] - hereNode.size() / 2 - 6;
            g.fill(x - 3, ty, x + 3, ty + 1, 0xFFFFFFFF);
            g.fill(x - 2, ty + 1, x + 2, ty + 2, 0xFFFFFFFF);
            g.fill(x - 1, ty + 2, x + 1, ty + 3, 0xFFFFFFFF);
        }
        SolarSystemLayout.Node selNode = SolarSystemLayout.byIndex(selected);
        if (selNode != null) {
            reticle(g, selNode, ox, oy);
        }
        if (hover >= 0) {
            SolarSystemLayout.Node node = SolarSystemLayout.byIndex(hover);
            if (node != null) {
                int[] c = SolarSystemLayout.position(node);
                int r = node.size() / 2 + 2;
                int x = ox + c[0];
                int y = oy + c[1];
                g.fill(x - r, y - r, x + r, y - r + 1, 0xFFFFFFFF);
                g.fill(x - r, y + r - 1, x + r, y + r, 0xFFFFFFFF);
                g.fill(x - r, y - r, x - r + 1, y + r, 0xFFFFFFFF);
                g.fill(x + r - 1, y - r, x + r, y + r, 0xFFFFFFFF);
            }
        }
        if (selNode != null) {
            nameTag(ink, selNode, ox, oy);
        }

        ink.fit(Component.translatable("gui.nerospace.rocket.map"), RocketConsoleLayout.MAP_TITLE_X,
                RocketConsoleLayout.MAP_TITLE_Y, RocketConsoleLayout.MAP_TITLE_MAX, SUBTLE, false);
        int reachable = 0;
        int total = 0;
        for (int i = 0; i < Destinations.all().size(); i++) {
            if (i == here) {
                continue;
            }
            total++;
            if (!this.revealed.contains(i) && DestinationSelection.selectable(i, mask, gate)) {
                reachable++;
            }
        }
        ink.fitRight(Component.translatable("gui.nerospace.rocket.map.in_range", reachable, total),
                RocketConsoleLayout.COUNTER_RIGHT, RocketConsoleLayout.COUNTER_Y, RocketConsoleLayout.COUNTER_MAX,
                COUNTER);

        if (hover >= 0) {
            ink.tooltip(bodyTooltip(hover, bodyState(hover, mask, gate, here, selected, tier)));
        }
    }

    /** Four white corner brackets round the selected body, each arm 3 px. */
    private static void reticle(GuiGraphicsExtractor g, SolarSystemLayout.Node node, int ox, int oy) {
        int[] c = SolarSystemLayout.position(node);
        int x = ox + c[0];
        int y = oy + c[1];
        int r = node.size() / 2 + 3;
        int arm = 3;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int ex = x + sx * r - (sx > 0 ? 1 : 0);
                int ey = y + sy * r - (sy > 0 ? 1 : 0);
                int hx0 = sx < 0 ? ex : ex - arm + 1;
                int vy0 = sy < 0 ? ey : ey - arm + 1;
                g.fill(hx0, ey, hx0 + arm, ey + 1, 0xFFFFFFFF);
                g.fill(ex, vy0, ex + 1, vy0 + arm, 0xFFFFFFFF);
            }
        }
    }

    /** A dotted square of half-size {@code r} round {@code (x, y)}: every second pixel on all four sides. */
    private static void dottedRing(GuiGraphicsExtractor g, int x, int y, int r, int colour) {
        for (int i = -r; i <= r; i += 2) {
            g.fill(x + i, y - r - 1, x + i + 1, y - r, colour);
            g.fill(x + i, y + r, x + i + 1, y + r + 1, colour);
            g.fill(x - r - 1, y + i, x - r, y + i + 1, colour);
            g.fill(x + r, y + i, x + r + 1, y + i + 1, colour);
        }
    }

    /** The selected world's name on a small plate in its accent, placed clear of the other bodies. */
    private void nameTag(DestinationPanel.Ink ink, SolarSystemLayout.Node node, int ox, int oy) {
        ResourceKey<Level> key = Destinations.byIndex(node.index());
        if (key == null) {
            return;
        }
        Component full = Destinations.displayName(key);
        Component name = ink.cut(full, 84);
        int tagW = ink.width(name) + 6;
        int[] r = SolarSystemLayout.tagRect(node.index(), tagW);
        int x = ox + r[0];
        int y = oy + r[1];
        ink.g.fill(x, y, x + r[2], y + r[3], PlanetAccents.of(key));
        ink.g.fill(x + 1, y + 1, x + r[2] - 1, y + r[3] - 1, 0xF00A1018);
        ink.text(name, x + 3 - this.leftPos, y + 2 - this.topPos, 0xFFFFFFFF, false);
        if (name != full && ink.hovered(x - this.leftPos, y - this.topPos, r[2], r[3])) {
            ink.tooltip(List.of(full));
        }
    }

    private Body bodyState(int index, int mask, int gate, int here, int selected, int rocketTier) {
        int bit = 1 << index;
        boolean inMask = (mask & bit) != 0;
        if (index == here && !inMask) {
            return Body.HERE;
        }
        if (index == selected) {
            return Body.SELECTED;
        }
        if ((gate & bit) != 0) {
            return Body.GATE;
        }
        if (this.revealed.contains(index)) {
            return Body.PREVIEW;
        }
        if (inMask) {
            return Body.AVAILABLE;
        }
        return unlockTier(index) > rocketTier ? Body.TIER : Body.RANGE;
    }

    private static int unlockTier(int index) {
        ResourceKey<Level> key = Destinations.byIndex(index);
        PlanetDefinition planet = key == null ? null : Planets.get(key);
        return planet != null ? planet.unlockTier() : 1;
    }

    /** Name; "Moon of" / "Orbits"; what a click does or why it cannot; gravity and suit (not for Home). */
    private List<Component> bodyTooltip(int index, Body state) {
        List<Component> lines = new ArrayList<>();
        ResourceKey<Level> key = Destinations.byIndex(index);
        if (key == null) {
            return lines;
        }
        lines.add(Destinations.displayName(key).copy().withStyle(ChatFormatting.WHITE));
        SolarSystemLayout.Node node = SolarSystemLayout.byIndex(index);
        if (node != null && node.moon()) {
            ResourceKey<Level> parent = Destinations.byIndex(node.parent());
            if (parent != null) {
                lines.add(Component.translatable(index == Destinations.STATION ? "gui.nerospace.rocket.map.orbits"
                        : "gui.nerospace.rocket.map.moon_of", Destinations.displayName(parent))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        MutableComponent reason = switch (state) {
            case AVAILABLE -> Component.translatable("gui.nerospace.rocket.map.click").withStyle(ChatFormatting.AQUA);
            case SELECTED -> Component.translatable("gui.nerospace.rocket.course_set").withStyle(ChatFormatting.GREEN);
            case HERE -> Component.translatable("gui.nerospace.card.here").withStyle(ChatFormatting.GOLD);
            case TIER, PREVIEW -> Component.translatable("gui.nerospace.rocket.lock.tier", unlockTier(index))
                    .withStyle(ChatFormatting.GOLD);
            case GATE -> Component.translatable("gui.nerospace.card.gate_tooltip").withStyle(ChatFormatting.GOLD);
            case RANGE -> Component.translatable("gui.nerospace.rocket.lock.range").withStyle(ChatFormatting.GOLD);
        };
        lines.add(reason);
        if (index != Destinations.HOME) {
            PlanetCardData d = cardData(index);
            lines.add(Component.literal(String.format(Locale.ROOT, "%.2f g · ", d.gravity()))
                    .append(Component.translatable(PlanetCardData.suitKey(true, d.hazard(), d.needsRadLining(),
                            d.requiredSuit())))
                    .withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    // --- Destination card ----------------------------------------------------

    /** The card: the clicked Observatory preview, else the selection when it is in range; the focus stand-in. */
    private void drawCard(DestinationPanel.Ink ink, int selected, boolean previewShown, boolean listOpen) {
        int index = previewShown ? this.previewIndex
                : (selected >= 0 && (this.menu.getDestinationMask() & (1 << selected)) != 0 ? selected : -1);
        SolarSystemLayout.Node node = index >= 0 ? SolarSystemLayout.byIndex(index) : null;
        ResourceKey<Level> key = index >= 0 ? Destinations.byIndex(index) : null;
        if (node == null || key == null) {
            this.cardFocus.show(null);
            showTabs(false);
            return;
        }
        PlanetCardData data = cardData(index);
        PlanetDefinition planet = Planets.get(key);
        int tier = this.menu.getTier().level();
        List<GearRequirements.Need> needs = planet == null ? List.of()
                : GearRequirements.forPlanet(planet, tier, gearWorn());
        Component note = null;
        if (previewShown) {
            ResourceKey<Level> selKey = Destinations.byIndex(selected);
            note = Component.translatable("gui.nerospace.rocket.preview_note",
                    selKey != null ? Destinations.displayName(selKey) : Component.empty());
        } else if (data.chosenPad().isEmpty()) {
            note = Component.translatable("gui.nerospace.card.no_pad");
        }
        List<PackingList.Need> bring = packing(index, planet);
        showTabs(true);
        label(this.needsTab, "gui.nerospace.rocket.tab.needs",
                needs.stream().filter(GearRequirements.Need::met).count(), needs.size());
        label(this.bringTab, "gui.nerospace.rocket.tab.bring",
                bring.stream().filter(PackingList.Need::met).count(), bring.size());
        this.needsTab.setSelected(!this.bringOpen);
        this.bringTab.setSelected(this.bringOpen);
        DestinationPanel.draw(ink, new DestinationPanel.Model(data, node.icon(), previewShown, planet, needs, tier,
                this.bringOpen ? bring : null, note));
        this.cardFocus.show(listOpen ? null : data);
    }

    private void showTabs(boolean shown) {
        //? if >=26.4 {
        this.needsTab.setVisible(shown);
        this.bringTab.setVisible(shown);
        //?} else {
        /*this.needsTab.visible = shown;
        this.bringTab.visible = shown;
        *///?}
    }

    /** "Needs 1/2", or the bare word when the list is empty; the label changes only with the numbers. */
    private static void label(SpaceButton tab, String key, long met, int all) {
        Component text = all == 0 ? Component.translatable(key)
                : Component.translatable("gui.nerospace.rocket.tab.count", Component.translatable(key), met, all);
        if (!text.equals(tab.getMessage())) {
            tab.setMessage(text);
        }
    }

    /** What to pack for the world at {@code index}, ticked off against the player's own inventory. */
    private List<PackingList.Need> packing(int index, @Nullable PlanetDefinition planet) {
        PackingList.Trip trip;
        if (index == Destinations.HOME || planet == null) {
            trip = PackingList.Trip.HOME;
        } else if (index == Destinations.STATION) {
            int dock = shownDock();
            trip = dock == DockSelection.NEW_STATION || dock == DockSelection.ORIGIN ? PackingList.Trip.NEW_STATION
                    : PackingList.Trip.STATION;
        } else {
            trip = planet.traits().airless() ? PackingList.Trip.AIRLESS_WORLD : PackingList.Trip.WORLD;
        }
        return PackingList.of(trip, this.menu.getFuel(), this.menu.getFuelCost(), this::carried);
    }

    /** How many of {@code kind} the player carries. */
    private int carried(PackingList.Kind kind) {
        if (this.minecraft == null || this.minecraft.player == null) {
            return 0;
        }
        Inventory inventory = this.minecraft.player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && counts(kind, stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean counts(PackingList.Kind kind, ItemStack stack) {
        Item item = stack.getItem();
        return switch (kind) {
            case PICKAXE -> stack.is(ItemTags.PICKAXES);
            case BED -> stack.is(ItemTags.BEDS);
            case FOOD -> item.components().has(net.minecraft.core.component.DataComponents.FOOD);
            default -> kind.items().contains(BuiltInRegistries.ITEM.getKey(item).toString());
        };
    }

    /** The "Dock at" / "Land at" buttons: glyph and name only, the full sentence in the tooltip. */
    private void landingRow(int selected, boolean previewShown, long now) {
        reconcilePicks(now);
        boolean stationDest = this.menu.isStationDestination();
        boolean padDest = this.menu.isPadDestination();
        boolean listOpen = this.picker.isOpen();
        boolean shown = !listOpen && !previewShown;
        //? if >=26.4 {
        this.stationButton.setVisible(stationDest && shown);
        //?} else {
        /*this.stationButton.visible = stationDest && shown;
        *///?}
        this.stationButton.active = stationDest;
        //? if >=26.4 {
        this.stationCycleButton.setVisible(stationDest && shown);
        //?} else {
        /*this.stationCycleButton.visible = stationDest && shown;
        *///?}
        this.stationCycleButton.active = stationDest;
        if (stationDest) {
            Component name = ClientStations.label(shownDock());
            this.stationButton.setMessage(name);
            Component sentence = Component.translatable("gui.nerospace.rocket.dock_at", name);
            String text = sentence.getString();
            if (!text.equals(this.stationTipFor)) {
                this.stationTipFor = text;
                this.stationButton.setTooltip(Tooltip.create(sentence));
            }
        }
        //? if >=26.4 {
        this.padButton.setVisible(padDest && shown);
        //?} else {
        /*this.padButton.visible = padDest && shown;
        *///?}
        this.padButton.active = padDest;
        //? if >=26.4 {
        this.padCycleButton.setVisible(padDest && shown);
        //?} else {
        /*this.padCycleButton.visible = padDest && shown;
        *///?}
        this.padCycleButton.active = padDest;
        if (padDest) {
            Component name = LandingLists.padLabel(Destinations.byIndex(selected), shownPad());
            this.padButton.setMessage(name);
            Component sentence = Component.translatable("gui.nerospace.rocket.land_at", name);
            String text = sentence.getString();
            if (!text.equals(this.padTipFor)) {
                this.padTipFor = text;
                this.padButton.setTooltip(Tooltip.create(sentence));
            }
        }
        if (listOpen && !(this.pickerDock ? stationDest : padDest)) {
            this.picker.close(); // the destination changed under the list
        }
    }

    // --- Systems and launch wells --------------------------------------------

    private void drawSystems(GuiGraphicsExtractor g, DestinationPanel.Ink ink) {
        long tick = gameTick();
        int fuel = this.menu.getFuel();
        int oxygen = this.menu.getOxygen();
        int power = this.menu.getPower();
        this.fuelWindow.sample(tick, fuel);
        this.oxygenWindow.sample(tick, oxygen);
        this.powerWindow.sample(tick, power);

        int fpct = this.menu.getFuelPercent();
        gaugeRow(g, ink, 0, Glyphs.Glyph.FUEL, "gui.nerospace.rocket.fuel_label", fpct, FUEL, 0xFFFFC9B0);
        int[] bar = RocketConsoleLayout.gaugeBar(0);
        fluidGauge(g, bar[0], bar[1], bar[2], bar[3], fpct / 100f, FUEL);
        int opct = this.menu.getOxygenPercent();
        gaugeRow(g, ink, 1, Glyphs.Glyph.O2, "gui.nerospace.rocket.oxygen_label", opct, O2, 0xFFBFEFFF);
        bar = RocketConsoleLayout.gaugeBar(1);
        fluidGauge(g, bar[0], bar[1], bar[2], bar[3], opct / 100f, O2);
        int ppct = this.menu.getPowerPercent();
        gaugeRow(g, ink, 2, Glyphs.Glyph.POWER, "gui.nerospace.rocket.power_label", ppct, POWER, 0xFFF6DC8A);
        bar = RocketConsoleLayout.gaugeBar(2);
        segGauge(g, bar[0], bar[1], bar[2], bar[3], ppct / 100f, POWER);

        int[] hover = RocketConsoleLayout.gaugeHover(0);
        gaugeTooltip(hover[0], hover[1], hover[2], hover[3], lines -> {
            GaugeTooltips.tank(lines, GaugeTooltips.tr("rocket_fuel"), Component.translatable("block.nerospace.rocket_fuel"),
                    fuel, this.menu.getCapacity(), this.fuelWindow.perTick());
            if (this.menu.getFuelCost() > 0) {
                lines.add(GaugeTooltips.tr("trip_cost", GaugeMath.grouped(this.menu.getFuelCost())));
            }
        });
        hover = RocketConsoleLayout.gaugeHover(1);
        gaugeTooltip(hover[0], hover[1], hover[2], hover[3], lines -> GaugeTooltips.tank(lines,
                GaugeTooltips.tr("rocket_oxygen"), Component.translatable("gas.nerospace.oxygen"), oxygen,
                this.menu.getOxygenCapacity(), this.oxygenWindow.perTick()));
        hover = RocketConsoleLayout.gaugeHover(2);
        gaugeTooltip(hover[0], hover[1], hover[2], hover[3], lines -> {
            GaugeTooltips.energy(lines, GaugeTooltips.tr("rocket_power"), power, this.menu.getPowerCapacity(),
                    this.powerWindow.perTick(), -1, -1);
            lines.add(GaugeTooltips.tr("rocket_power.source"));
            lines.add(GaugeTooltips.tr("rocket_power.optional"));
        });

        // Fuel intake: the cost of one trip beside the slot.
        int cost = this.menu.getFuelCost();
        ink.fit(Component.translatable("gui.nerospace.rocket.trip_label"), RocketConsoleLayout.TRIP_X,
                RocketConsoleLayout.TRIP_LABEL_Y, RocketConsoleLayout.TRIP_MAX, SUBTLE, false);
        Component value = cost > 0
                ? Component.translatable("gui.nerospace.rocket.trip_value", GaugeMath.grouped(cost))
                : Component.literal("—");
        ink.fit(value, RocketConsoleLayout.TRIP_X, RocketConsoleLayout.TRIP_VALUE_Y, RocketConsoleLayout.TRIP_MAX,
                fuel < cost ? WARN : TITLE, false);
        int[] trip = RocketConsoleLayout.TRIP_HOVER;
        if (ink.hovered(trip[0], trip[1], trip[2], trip[3])) {
            List<Component> lines = new ArrayList<>();
            if (cost > 0) {
                lines.add(GaugeTooltips.tr("trip_cost", GaugeMath.grouped(cost)));
            }
            lines.add(Component.translatable("gui.nerospace.rocket.intake.tooltip"));
            ink.tooltip(lines);
        }
    }

    /** One gauge row's glyph, label (dropped when it does not fit) and percentage. */
    private void gaugeRow(GuiGraphicsExtractor g, DestinationPanel.Ink ink, int row, Glyphs.Glyph glyph, String labelKey,
            int pct, int colour, int textColour) {
        int y = RocketConsoleLayout.GAUGE_TEXT_Y[row];
        Glyphs.draw(g, glyph, this.leftPos + RocketConsoleLayout.GAUGE_X, this.topPos + y, colour);
        ink.drop(Component.translatable(labelKey), RocketConsoleLayout.GAUGE_LABEL_X, y,
                RocketConsoleLayout.GAUGE_LABEL_MAX, textColour);
        ink.fitRight(Component.literal(pct + "%"), RocketConsoleLayout.GAUGE_PCT_RIGHT, y, 26, textColour);
    }

    private void drawLaunch(DestinationPanel.Ink ink, long now) {
        boolean padValid = this.menu.isPadValid();
        boolean ready = this.menu.isLaunchable();
        String statusKey;
        int statusColor;
        if (!padValid) {
            statusKey = "gui.nerospace.rocket.pad_blocked";
            statusColor = ACCENT;
        } else if (!ready && this.menu.isOxygenShort()) {
            statusKey = "gui.nerospace.rocket.needs_oxygen"; // 2.1: the shared reserve does not cover every seat
            statusColor = WARN;
        } else if (!ready) {
            statusKey = "gui.nerospace.rocket.needs_fuel";
            statusColor = WARN;
        } else {
            statusKey = "gui.nerospace.rocket.pad_ready";
            statusColor = GOOD;
        }
        int[] light = RocketConsoleLayout.STATUS_LIGHT;
        fill(ink.g, light, statusColor);
        fill(ink.g, new int[] { light[0], light[1], light[2], 1 }, 0x66FFFFFF);
        Component statusText = Component.translatable(statusKey);
        int lines = ink.wrapLines(statusText, RocketConsoleLayout.STATUS_W).size();
        ink.wrap2(statusText, RocketConsoleLayout.STATUS_X,
                lines >= 2 ? RocketConsoleLayout.STATUS_Y_TWO : RocketConsoleLayout.STATUS_Y_ONE,
                RocketConsoleLayout.STATUS_W, statusColor);

        this.launchButton.active = ready;
        this.launchButton.setSelected(ready && ((now / 500L) & 1L) == 0L);
        String tipFor = ready ? null : statusKey;
        if (tipFor == null ? this.launchTipFor != null : !tipFor.equals(this.launchTipFor)) {
            this.launchTipFor = tipFor;
            this.launchButton.setTooltip(tipFor == null ? null : Tooltip.create(statusText));
        }
        updateSeatButton();
    }

    // --- Dock / pad lists ----------------------------------------------------

    private boolean hasCharter() {
        return this.minecraft != null && this.minecraft.player != null && RocketEntity.hasCharter(this.minecraft.player);
    }

    /** The docking slot to show: the optimistic pick while pending, else the synced slot. */
    private int shownDock() {
        return this.dockPending.shown(DockSelection.encode(this.menu.getStationSlot())) - 2;
    }

    /** The pad index to show: the optimistic pick while pending, else the synced index. */
    private int shownPad() {
        return this.padPending.shown(PadSelection.encode(this.menu.getPadIndex())) - 1;
    }

    /** Settles the optimistic dock / pad picks; a refusal shows the amber banner with the server's reason. */
    private void reconcilePicks(long now) {
        int code = this.menu.getLastPickOutcomeCode();
        if (this.dockPending.reconcile(DockSelection.encode(this.menu.getStationSlot()), code, now)
                == PendingSelection.Result.REFUSED) {
            showStatus(Component.translatable(DestinationSelection.refusalKey(this.dockPending.refusal())), now);
        }
        if (this.padPending.reconcile(PadSelection.encode(this.menu.getPadIndex()), code, now)
                == PendingSelection.Result.REFUSED) {
            showStatus(Component.translatable(DestinationSelection.refusalKey(this.padPending.refusal())), now);
        }
    }

    private void openPicker(boolean dock) {
        this.pickerDock = dock;
        playClick();
        int[] p = RocketConsoleLayout.PICKER;
        this.picker.open(Component.translatable(dock ? "gui.nerospace.picker.dock_title" : "gui.nerospace.picker.land_title"),
                dock ? LandingLists.docks(hasCharter()) : LandingLists.pads(Destinations.byIndex(shownSelection())),
                dock ? shownDock() : shownPad(), this.leftPos + p[0], this.topPos + p[1], p[2], p[3]);
    }

    /** Picks a row: highlighted at once, sent to the server, and reconciled with the synced value. */
    private void pick(LandingPicker.Entry entry) {
        long now = System.currentTimeMillis();
        this.picker.close();
        playClick();
        int code = this.menu.getLastPickOutcomeCode();
        if (this.pickerDock) {
            if (entry.value() == DockSelection.NEW_STATION && !hasCharter()) {
                showStatus(Component.translatable(DestinationSelection.refusalKey(
                        DestinationSelection.Outcome.NO_CHARTER)), now);
                return;
            }
            this.dockPending.begin(DockSelection.encode(entry.value()), DockSelection.encode(this.menu.getStationSlot()),
                    code, now);
            sendButton(DockSelection.buttonFor(entry.value()));
        } else {
            this.padPending.begin(PadSelection.encode(entry.value()), PadSelection.encode(this.menu.getPadIndex()),
                    code, now);
            sendButton(PadSelection.buttonFor(entry.value()));
        }
        this.status = null;
    }

    private void showStatus(Component reason, long now) {
        showNotice(Component.translatable("gui.nerospace.dest.cant_select", reason), now);
    }

    private void showNotice(Component text, long now) {
        this.status = text;
        this.statusUntil = now + 2500L;
    }

    /** The player-facing reason for a refused pick of {@code index}. */
    private Component reasonFor(DestinationSelection.Outcome outcome, int index) {
        if (outcome == DestinationSelection.Outcome.PREVIEW) {
            return Component.translatable("gui.nerospace.card.tier_tooltip", unlockTier(index));
        }
        return Component.translatable(DestinationSelection.refusalKey(outcome));
    }

    /** The server's reason for a refused pick; the generic "kept its course" only when the server never answered. */
    private Component refusalReason(@Nullable DestinationSelection.Outcome outcome, int index) {
        return outcome == null ? Component.translatable(DestinationSelection.refusalKey(null))
                : reasonFor(outcome, index);
    }

    /** The displayed selection: the optimistic pick while it is pending, else the synced index. */
    private int shownSelection() {
        return this.pending.shown(this.menu.getDestinationIndex());
    }

    private void rebuildRevealed() {
        this.revealed.clear();
        this.revealed.addAll(revealedLocked(this.menu.getDestinationMask(), hereIndex(), this.menu.getTier().level(),
                this.menu.getRevealCount()));
    }

    /**
     * The next {@code count} locked destinations in tier order (unlock tier, then destination index): planets this
     * rocket's tier cannot reach yet, never the current world. A gate-locked world (Nyxara) is included and stays
     * unselectable. Planet data only.
     */
    static List<Integer> revealedLocked(int mask, int here, int rocketTier, int count) {
        List<Integer> out = new ArrayList<>();
        if (count <= 0) {
            return out;
        }
        List<int[]> locked = new ArrayList<>(); // {unlockTier, index}
        List<ResourceKey<Level>> all = Destinations.all();
        for (int i = 0; i < all.size(); i++) {
            PlanetDefinition planet = Planets.get(all.get(i));
            if ((mask & (1 << i)) == 0 && i != here && planet != null && planet.unlockTier() > rocketTier) {
                locked.add(new int[] { planet.unlockTier(), i });
            }
        }
        locked.sort((a, b) -> a[0] != b[0] ? Integer.compare(a[0], b[0]) : Integer.compare(a[1], b[1]));
        for (int k = 0; k < Math.min(count, locked.size()); k++) {
            out.add(locked.get(k)[1]);
        }
        return out;
    }

    private int hereIndex() {
        return this.minecraft != null && this.minecraft.level != null
                ? Destinations.indexOf(this.minecraft.level.dimension()) : -1;
    }

    /** Fills a card from client state only: planet traits, the synced clock/weather, the pad name. */
    private PlanetCardData cardData(int index) {
        ResourceKey<Level> key = Destinations.byIndex(index);
        if (key == null) {
            key = Level.OVERWORLD;
        }
        PlanetDefinition planet = Planets.get(key);
        PlanetTraits traits = planet != null ? planet.traits() : null;
        Level level = this.minecraft != null ? this.minecraft.level : null;
        boolean current = level != null && level.dimension().equals(key);
        int mask = this.menu.getDestinationMask();
        boolean reachable = (mask & (1 << index)) != 0;
        boolean here = current && !reachable;
        boolean gate = (this.menu.getGateMask() & (1 << index)) != 0;
        boolean tierLocked = this.revealed.contains(index); // an Observatory preview
        PlanetCardData.State state = PlanetCardData.stateFor(here, gate && !tierLocked, tierLocked,
                index == shownSelection());
        double gravity = traits != null ? traits.defaultGravity() : 1.0D;
        Hazard hazard = traits != null ? traits.hazard() : Hazard.NONE;
        boolean rad = traits != null && planet != null
                && PlanetCardData.needsRadLining(traits.radiation(), hazard, planet.weather().event());
        boolean fixed = traits != null && traits.fixedClock();
        boolean hasDay = traits == null || !fixed;
        float phase = current ? (float) ClientPlanetClock.phase(level)
                : (planet != null && fixed ? (float) planet.pinnedPhase() : 0.5F);
        WeatherEvent weather = current ? ClientPlanetWeather.event(level) : WeatherEvent.NONE;
        float intensity = current ? ClientPlanetWeather.intensity(level) : 0.0F;
        OxygenManager.SuitTier suit = traits == null ? OxygenManager.SuitTier.NONE
                : PlanetCardData.requiredSuit(traits.airless(), hazard, traits.temperatureBand());
        return new PlanetCardData(key, Destinations.displayName(key), gravity, hazard, suit, rad, weather, intensity,
                phase, fixed, hasDay, chosenPad(key), state, planet != null ? planet.unlockTier() : 1);
    }

    private Optional<Component> chosenPad(ResourceKey<Level> key) {
        if (key.equals(za.co.neroland.nerospace.registry.ModDimensions.STATION_LEVEL)) {
            return Optional.of(Component.translatable("gui.nerospace.card.dock", ClientStations.label(shownDock())));
        }
        String dimId = key.identifier().toString();
        if (ClientPads.count(dimId) == 0) {
            return Optional.empty(); // no pad there: a Landing Pod will be placed
        }
        return Optional.of(Component.translatable("gui.nerospace.card.pad", padLabel(key)));
    }

    private String padLabel(@Nullable ResourceKey<Level> key) {
        int idx = shownPad();
        if (idx < 0 || key == null) {
            return Component.translatable("gui.nerospace.card.pad_auto").getString();
        }
        String name = ClientPads.name(key.identifier().toString(), idx);
        return name != null ? name : this.menu.getPadName();
    }

    // --- Input ---------------------------------------------------------------

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        MouseButtonEvent event = new MouseButtonEvent(mouseX, mouseY, button);
    *///?}
        // Never compare against a literal button number: 26.3 moved input to SDL, where the left button is 1
        // (GLFW, up to 26.2, used 0). InputConstants carries the right value for each version.
        if (this.picker.isOpen()) {
            // The open list owns the mouse: a row picks, anywhere else closes it.
            LandingPicker.Entry row = event.button() == InputConstants.MOUSE_BUTTON_LEFT
                    ? this.picker.at(event.x(), event.y()) : null;
            if (row != null) {
                pick(row);
            } else if (!this.picker.contains(event.x(), event.y())) {
                this.picker.close();
            }
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int hit = mapHit(event.x(), event.y());
            if (hit >= 0) {
                clickBody(hit);
                return true;
            }
        }
        // The card is a drawing: its focus stand-in serves the keyboard only, so a click never presses it.
        boolean focusActive = this.cardFocus != null && this.cardFocus.active;
        if (focusActive) {
            this.cardFocus.active = false;
        }
        try {
            //? if >=1.21.9 {
            return super.mouseClicked(event, doubleClick);
            //?} else {
            /*return super.mouseClicked(event.x(), event.y(), event.button());
            *///?}
        } finally {
            if (focusActive) {
                this.cardFocus.active = true;
            }
        }
    }

    /** The map body under the screen position, or −1. */
    private int mapHit(double x, double y) {
        int[] map = RocketConsoleLayout.MAP;
        return SolarSystemLayout.hit((int) Math.floor(x) - this.leftPos - map[0],
                (int) Math.floor(y) - this.topPos - map[1]);
    }

    /** A click on a map body (design spec 5.4): select, preview, or say why not. */
    private void clickBody(int index) {
        long now = System.currentTimeMillis();
        int selected = shownSelection();
        Body state = bodyState(index, this.menu.getDestinationMask(), this.menu.getGateMask(), hereIndex(), selected,
                this.menu.getTier().level());
        switch (state) {
            case SELECTED -> this.previewIndex = -1; // back from a preview to the course
            case PREVIEW -> {
                // An Observatory preview: toggles the card, never selectable — say why.
                this.previewIndex = this.previewIndex == index ? -1 : index;
                playClick();
                showStatus(reasonFor(DestinationSelection.Outcome.PREVIEW, index), now);
            }
            case TIER -> showNotice(Component.translatable("gui.nerospace.rocket.lock.tier", unlockTier(index)), now);
            default -> {
                this.previewIndex = -1;
                select(index);
            }
        }
    }

    /** Picks {@code index}: highlighted at once, sent to the server, and reconciled with the synced value. */
    private void select(int index) {
        long now = System.currentTimeMillis();
        int synced = this.menu.getDestinationIndex();
        int mask = this.menu.getDestinationMask();
        int gate = this.menu.getGateMask();
        DestinationSelection.Outcome outcome = DestinationSelection.evaluateCard(index, mask, gate,
                this.pending.shown(synced), index == hereIndex(), false);
        DestinationTrace.log("rocket screen {} click index {} mask {} gate {} -> {}", this.menu.containerId, index,
                mask, gate, outcome);
        if (outcome == DestinationSelection.Outcome.OK) {
            this.pending.begin(index, synced, this.menu.getLastOutcomeCode(), now);
            this.status = null;
            playClick();
            sendButton(RocketMenu.SELECT_DEST_BASE + index);
        } else if (!outcome.accepted()) {
            showStatus(reasonFor(outcome, index), now);
        }
    }

    /** Selects the previous ({@code dir} −1) or next (+1) selectable world in map order; no wrap. */
    private void stepSelection(int dir) {
        int mask = this.menu.getDestinationMask();
        int gate = this.menu.getGateMask();
        int current = shownSelection();
        int next = SolarSystemLayout.step(current, dir,
                i -> !this.revealed.contains(i) && DestinationSelection.selectable(i, mask, gate));
        if (next >= 0 && next != current) {
            this.previewIndex = -1;
            select(next);
        }
    }

    /** Up/Left and Down/Right step the selection through the map; Enter launches when ready. */
    //? if >=1.21.9 {
    @Override
    public boolean keyPressed(KeyEvent event) {
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        KeyEvent event = new KeyEvent(keyCode, scanCode, modifiers);
    *///?}
        if (this.picker.isOpen()) {
            // The open list owns the keyboard: Up/Down move, Enter picks, Escape closes the list (not the screen).
            if (event.isUp() || event.isDown()) {
                this.picker.moveFocus(event.isUp() ? -1 : 1);
                return true;
            }
            if (event.isConfirmation()) {
                LandingPicker.Entry row = this.picker.focused();
                if (row != null) {
                    pick(row);
                }
                return true;
            }
            if (event.isEscape()) {
                this.picker.close();
                return true;
            }
            if (event.isLeft() || event.isRight()) {
                return true;
            }
        }
        if (event.isUp() || event.isDown() || event.isLeft() || event.isRight()) {
            stepSelection(event.isUp() || event.isLeft() ? -1 : 1);
            return true;
        }
        if (event.isConfirmation() && this.launchButton != null && this.launchButton.active
                && !this.pending.active()) {
            playClick();
            sendButton(RocketMenu.BUTTON_LAUNCH);
            return true;
        }
        //? if >=1.21.9 {
        return super.keyPressed(event);
        //?} else {
        /*return super.keyPressed(event.key(), event.scancode(), event.modifiers());
        *///?}
    }

    /**
     * The Take seat button follows the server's per-viewer answer: pressable when a seat is free, "Seated" once
     * aboard, "Full n/n" when every seat is taken, and greyed out with the reason while the hull is sealed or out of
     * reach. The label and tooltip are rebuilt only when the state or crew count changes.
     */
    private void updateSeatButton() {
        Crew.SeatAnswer answer = this.menu.getSeatAnswer();
        int crew = this.menu.getCrew();
        if (answer == this.seatShown && crew == this.seatCrewShown) {
            return;
        }
        this.seatShown = answer;
        this.seatCrewShown = crew;
        int seats = this.menu.getMaxCrew();
        Component label = Component.translatable("gui.nerospace.rocket.take_seat");
        Component tip;
        boolean active = false;
        switch (answer) {
            case ALREADY_ABOARD -> {
                label = Component.translatable("gui.nerospace.rocket.seated");
                tip = Component.translatable("gui.nerospace.rocket.seated.tooltip", crew, seats);
            }
            case FULL -> {
                label = Component.translatable("gui.nerospace.rocket.seats_full", crew, seats);
                tip = Component.translatable("gui.nerospace.rocket.seats_full.tooltip");
            }
            case IN_FLIGHT -> tip = Component.translatable("gui.nerospace.rocket.seat_in_flight");
            case OUT_OF_REACH -> tip = Component.translatable("gui.nerospace.rocket.seat_reach");
            case UNCREWED -> tip = Component.translatable("gui.nerospace.rocket.seat_uncrewed");
            default -> { // OK; the server re-checks every press (and the viewer and sneak) anyway
                active = true;
                tip = crew == 0 ? Component.translatable("gui.nerospace.rocket.take_seat.pilot")
                        : Component.translatable("gui.nerospace.rocket.take_seat.crew", crew, seats);
            }
        }
        this.seatButton.active = active;
        this.seatButton.setSelected(answer == Crew.SeatAnswer.ALREADY_ABOARD);
        this.seatButton.setMessage(label);
        this.seatButton.setTooltip(Tooltip.create(tip));
    }

    private void playClick() {
        if (this.minecraft != null) {
            AbstractWidget.playButtonClickSound(this.minecraft.getSoundManager());
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.picker.isOpen()) {
            if (scrollY != 0.0D && this.picker.contains(mouseX, mouseY)) {
                this.picker.scrollBy(scrollY > 0.0D ? -1 : 1);
            }
            return true;
        }
        if (scrollY != 0.0D && RocketConsoleLayout.inside(RocketConsoleLayout.MAP, mouseX - this.leftPos,
                mouseY - this.topPos)) {
            stepSelection(scrollY > 0.0D ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // --- Slot wells ----------------------------------------------------------

    private void slotWell(GuiGraphicsExtractor g, int dx, int dy) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x - 1, y - 1, x + 17, y + 17, INK);
        g.fill(x, y, x + 16, y + 16, WELL);
    }

    /** The fuel-intake recess: framed in fuel orange, pulsing while empty. */
    private void fuelSlotWell(GuiGraphicsExtractor g, int dx, int dy) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        boolean empty = !this.menu.slots.get(0).hasItem();
        boolean lit = !empty || ((System.currentTimeMillis() / 500L) & 1L) == 0L;
        int rim = lit ? FUEL : dim(FUEL, 0.45F);
        g.fill(x - 2, y - 2, x + 18, y + 18, rim);
        g.fill(x - 1, y - 1, x + 17, y + 17, INK);
        g.fill(x, y, x + 16, y + 16, 0xFF1A1208);
    }

    private static int dim(int argb, float f) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * f);
        int gg = (int) (((argb >> 8) & 0xFF) * f);
        int b = (int) ((argb & 0xFF) * f);
        return (a << 24) | (r << 16) | (gg << 8) | b;
    }

    private GearRequirements.Worn gearWorn() {
        var player = this.minecraft == null ? null : this.minecraft.player;
        if (player == null) {
            return GearRequirements.Worn.NONE;
        }
        var reading = SuitView.worn(player);
        return new GearRequirements.Worn(reading.suit(), reading.radLined(),
                ExtraHazards.lined(player, SuitIds.ACID_LINING),
                ExtraHazards.lined(player, SuitIds.PRESSURE_LINING));
    }

    public static int accentFor(@Nullable ResourceKey<Level> key) {
        return PlanetAccents.of(key);
    }

    private void sendButton(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }
}
