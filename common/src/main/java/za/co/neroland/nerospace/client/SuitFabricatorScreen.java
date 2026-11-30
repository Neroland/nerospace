package za.co.neroland.nerospace.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.suit.SuitFabricatorMenu;

/**
 * Suit Fabricator, on a standard 176x166 panel ({@code textures/gui/suit_fabricator.png}, drawn by
 * {@code tools/gen_suit_art.py} to the same numbers as {@link SuitFabricatorMenu}): a vertical energy gauge on the
 * left, the piece and module sockets in the middle, and the Fit / Remove Module / Clear Weave buttons on the right,
 * all inside one well above the player inventory. The how-to text is a tooltip on the {@code ?} in the title row.
 */
public class SuitFabricatorScreen extends TexturedContainerScreen<SuitFabricatorMenu> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/suit_fabricator.png");
    private static final int ACCENT = 0xFF3CC8E6;

    /** Energy gauge trough (panel-relative x, y, w, h); filled from the bottom. */
    static final int GAUGE_X = 12;
    static final int GAUGE_Y = 30;
    static final int GAUGE_W = 8;
    static final int GAUGE_H = 36;
    /** The button column. */
    static final int BUTTON_X = 86;
    static final int BUTTON_W = 80;
    static final int BUTTON_H = 14;
    static final int[] BUTTON_Y = { 20, 36, 52 };
    /** The "?" in the title row that carries the how-to tooltip. */
    static final int HELP_X = 160;
    static final int HELP_Y = 5;

    private SpaceButton fit;
    private SpaceButton removeModule;
    private SpaceButton clearWeave;
    private final GaugeMath.RateWindow energyWindow = new GaugeMath.RateWindow();

    public SuitFabricatorScreen(SuitFabricatorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TEXTURE, ACCENT, 176, 166);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
    }

    @Override
    protected void init() {
        super.init();
        this.fit = button(0, "fit", SuitFabricatorMenu.BUTTON_FIT);
        this.removeModule = button(1, "remove_module", SuitFabricatorMenu.BUTTON_REMOVE_MODULE);
        this.clearWeave = button(2, "clear_weave", SuitFabricatorMenu.BUTTON_CLEAR_WEAVE);
        updateButtons();
    }

    private SpaceButton button(int row, String key, int id) {
        SpaceButton b = new SpaceButton(this.leftPos + BUTTON_X, this.topPos + BUTTON_Y[row], BUTTON_W, BUTTON_H,
                Component.translatable("gui.nerospace.suit_fabricator." + key), ACCENT, x -> send(id));
        b.setTooltip(Tooltip.create(Component.translatable("gui.nerospace.suit_fabricator." + key + ".tooltip")));
        return this.addRenderableWidget(b);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    /** Fit needs a piece and something to fit; the removals need a piece. The server checks the rest. */
    private void updateButtons() {
        boolean piece = this.menu.getSlot(0).hasItem();
        this.fit.active = piece && this.menu.getSlot(1).hasItem();
        this.removeModule.active = piece;
        this.clearWeave.active = piece;
    }

    private void send(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        int perMille = this.menu.energyPerMille();
        int filled = perMille * GAUGE_H / 1000;
        int x = this.leftPos + GAUGE_X;
        int bottom = this.topPos + GAUGE_Y + GAUGE_H;
        if (filled > 0) {
            g.fill(x, bottom - filled, x + GAUGE_W, bottom, ACCENT);
            g.fill(x, bottom - filled, x + GAUGE_W, bottom - filled + 1, 0x55FFFFFF); // top sheen
        }
        long stored = (long) perMille * SuitFabricatorMenu.ENERGY_CAPACITY / 1000;
        this.energyWindow.sample(gameTick(), stored);
        gaugeTooltip(GAUGE_X, GAUGE_Y, GAUGE_W, GAUGE_H, lines -> GaugeTooltips.energy(lines,
                Component.translatable("gui.nerospace.suit_fabricator.energy"), stored,
                SuitFabricatorMenu.ENERGY_CAPACITY, this.energyWindow.perTick(), -1, -1));

        label(g, Component.literal("?"), HELP_X + 1, HELP_Y + 1, ACCENT);
        gaugeTooltip(HELP_X, HELP_Y, 8, 10,
                lines -> lines.add(Component.translatable("gui.nerospace.suit_fabricator.hint")));
        if (!this.menu.getSlot(0).hasItem()) {
            gaugeTooltip(SuitFabricatorMenu.PIECE_X, SuitFabricatorMenu.SLOT_Y, 16, 16,
                    lines -> lines.add(Component.translatable("gui.nerospace.suit_fabricator.piece")));
        }
        if (!this.menu.getSlot(1).hasItem()) {
            gaugeTooltip(SuitFabricatorMenu.MODULE_X, SuitFabricatorMenu.SLOT_Y, 16, 16,
                    lines -> lines.add(Component.translatable("gui.nerospace.suit_fabricator.module")));
        }
    }
}
