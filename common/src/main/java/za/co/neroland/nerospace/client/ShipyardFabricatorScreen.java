package za.co.neroland.nerospace.client;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ui.Glyphs;
import za.co.neroland.nerospace.menu.ShipyardFabricatorMenu;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Part;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardCosts.Product;
import za.co.neroland.nerospace.world.station.shipyard.ShipyardFabricatorBlockEntity;

/** Screen of the Shipyard Fabricator: what to build, what it takes, the parts, and the build itself. */
public class ShipyardFabricatorScreen extends TexturedContainerScreen<ShipyardFabricatorMenu> {

    private static final Identifier NO_TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/shipyard_fabricator.png");
    private static final int ACCENT = 0xFFFF9A3C;
    private static final int HEADER = 0xFF33231A;
    private static final int GOOD = 0xFF9CF0C0;
    private static final int BAD = 0xFFFF6A5E;
    private static final int OWN = ShipyardFabricatorBlockEntity.SIZE;
    private static final int COST_Y = 36;

    private final GaugeMath.RateWindow energyWindow = new GaugeMath.RateWindow();
    private SpaceButton build;

    public ShipyardFabricatorScreen(ShipyardFabricatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, NO_TEXTURE, ACCENT, 176, 232);
        this.titleLabelX = 8;
        this.titleLabelY = 4;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 140;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(new IconButton(this.leftPos + 8, this.topPos + 19, 14, 13, Glyphs.Glyph.ARROW_L,
                tr("previous"), ACCENT, b -> send(ShipyardFabricatorMenu.BUTTON_PREVIOUS)));
        this.addRenderableWidget(new IconButton(this.leftPos + 154, this.topPos + 19, 14, 13, Glyphs.Glyph.ARROW_R,
                tr("next"), ACCENT, b -> send(ShipyardFabricatorMenu.BUTTON_NEXT)));
        this.build = new SpaceButton(this.leftPos + 122, this.topPos + 134, 46, 12, tr("build"), ACCENT,
                b -> send(ShipyardFabricatorMenu.BUTTON_BUILD));
        this.addRenderableWidget(this.build);
    }

    private void send(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.nerospace.shipyard_fabricator." + key, args);
    }

    private static Component name(String path) {
        Item item = ShipyardFabricatorBlockEntity.item(path);
        return item == null ? Component.empty() : item.getDefaultInstance().getHoverName();
    }

    /** Drawn, not blitted: a dark deck plate with a lit header strip, corner braces and slot wells. */
    @Override
    protected void drawPanel(GuiGraphicsExtractor g) {
        int l = this.leftPos;
        int t = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;
        g.fill(l - 2, t - 2, l + w + 2, t + h + 2, INK);
        g.fill(l, t, l + w, t + h, 0xFF101722);
        g.fill(l, t, l + w, t + 15, HEADER);
        g.fill(l, t + 15, l + w, t + 16, ACCENT);
        for (int x = 0; x < w; x += 12) {
            g.fill(l + x, t + 13, l + Math.min(w, x + 6), t + 15, 0x40FFFFFF);
        }
        g.fill(l + 2, t + h - 3, l + w - 2, t + h - 2, 0x30FFFFFF);
        for (Slot slot : this.menu.slots) {
            int x = l + slot.x;
            int y = t + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, slot.index < OWN ? ACCENT & 0x90FFFFFF : INK);
            g.fill(x, y, x + 16, y + 16, 0xFF0A1018);
        }
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        Product product = this.menu.product();
        g.fill(this.leftPos + 24, this.topPos + 19, this.leftPos + 152, this.topPos + 32, TROUGH);
        labelCentered(g, clip(name(product.item()), 124), 24, 128, 22, ACCENT);
        int row = 0;
        for (Part part : product.parts()) {
            int need = ShipyardCosts.needed(part, this.menu.discount());
            int have = this.menu.have(part);
            Component amount = Component.literal(have + " / " + need);
            int width = this.font.width(amount);
            int y = COST_Y + 10 * row++;
            label(g, clip(name(part.item()), 150 - width), 10, y, TITLE);
            label(g, amount, 166 - width, y, have >= need ? GOOD : BAD);
        }
        g.text(this.font, tr("saves", this.menu.discount()), this.leftPos + 120, this.topPos + 111, SUBTLE, false);
        hGauge(g, 120, 96, 26, 5, this.menu.progress() / 1000.0F, ACCENT);
        gaugeTooltip(120, 96, 26, 5, lines -> lines.add(tr("progress", this.menu.progress() / 10)));

        int energy = this.menu.energy();
        int max = ShipyardFabricatorBlockEntity.ENERGY_CAPACITY;
        segGauge(g, 9, 122, 158, 5, (float) energy / max, ACCENT);
        this.energyWindow.sample(gameTick(), energy);
        gaugeTooltip(9, 122, 158, 5,
                lines -> GaugeTooltips.energy(lines, energy, max, this.energyWindow.perTick(), -1, -1));

        ShipyardFabricatorBlockEntity.Status status = this.menu.status();
        int colour = switch (status) {
            case READY, BUILDING -> GOOD;
            case OUTPUT_FULL -> 0xFFFFD9A0;
            default -> BAD;
        };
        label(g, clip(tr("status." + status.name().toLowerCase(Locale.ROOT)), 110), 8, 130, colour);
        if (this.build != null) {
            this.build.setMessage(tr(this.menu.running() ? "stop" : "build"));
        }
    }

    private Component clip(Component text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        return Component.literal(this.font.plainSubstrByWidth(text.getString(), width - 6) + "…");
    }
}
