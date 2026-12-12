package za.co.neroland.nerospace.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.machine.quarry.MinerTier;
import za.co.neroland.nerospace.machine.quarry.QuarryControllerBlockEntity;
import za.co.neroland.nerospace.machine.quarry.QuarryMenu;

/**
 * Screen for the quarry controller: sci-fi panel with a power gauge, the dig state, current depth and a
 * fluid-buffer gauge, around the frame/output slots.
 */
public class QuarryScreen extends TexturedContainerScreen<QuarryMenu> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/quarry.png");
    private static final int ACCENT = MinerTier.TIER_1.accentColor();
    private static final int FLUID = 0xFF4FA8FF;
    private static final int CLOSED_SOCKET = 0xC0101820;

    private final GaugeMath.RateWindow energyWindow = new GaugeMath.RateWindow();
    private final GaugeMath.RateWindow fluidWindow = new GaugeMath.RateWindow();

    public QuarryScreen(QuarryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, TEXTURE, ACCENT, 176, 210);
        this.titleLabelX = 8;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 116;
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        // Shade the module sockets this tier does not open.
        for (int i = this.menu.openModuleSlots(); i < QuarryMenu.MAX_MODULE_SOCKETS; i++) {
            int x = this.leftPos + QuarryMenu.MODULE_X + i * 18;
            int y = this.topPos + 20;
            g.fill(x - 1, y - 1, x + 17, y + 17, CLOSED_SOCKET);
        }

        int energy = this.menu.getEnergy();
        int maxEnergy = this.menu.getMaxEnergy();
        float energyFrac = maxEnergy == 0 ? 0f : (float) energy / maxEnergy;
        int pct = maxEnergy == 0 ? 0 : energy * 100 / maxEnergy;

        label(g, Component.translatable("gui.nerospace.machine.power", pct), 8, 80, TITLE);
        segGauge(g, 8, 90, 160, 3, energyFrac, ACCENT);
        long stored = this.menu.energyStored();
        this.energyWindow.sample(gameTick(), stored);
        gaugeTooltip(8, 90, 160, 3, lines -> GaugeTooltips.energy(lines, stored, QuarryControllerBlockEntity.ENERGY_BUFFER, this.energyWindow.perTick(), -1, -1));

        QuarryControllerBlockEntity.State state = this.menu.getState();
        String pauseReason = this.menu.getPauseReason();
        Component stateLine = state == QuarryControllerBlockEntity.State.PAUSED && !pauseReason.isEmpty()
                ? Component.translatable("gui.nerospace.quarry.pause." + pauseReason)
                : Component.translatable("gui.nerospace.quarry.state." + state.name().toLowerCase(java.util.Locale.ROOT));
        label(g, stateLine, 8, 97, SUBTLE);
        // Depth rides the right edge of the status row, and only while actively digging (MINING /
        // BUILDING_FRAME), whose status texts are short. Paused/done/idle statuses can be long, so they
        // get the full 160px row to themselves — no fixed-x depth label to collide with (the depth
        // readout returns as soon as the dig resumes).
        if (state == QuarryControllerBlockEntity.State.MINING
                || state == QuarryControllerBlockEntity.State.BUILDING_FRAME) {
            int depth = Math.max(0, this.menu.getRefY() - this.menu.getCurrentY());
            Component depthLine = Component.translatable("gui.nerospace.quarry.depth", depth);
            label(g, depthLine, 168 - this.font.width(depthLine), 97, SUBTLE);
        }

        int fluid = this.menu.getFluid();
        int maxFluid = this.menu.getMaxFluid();
        float fluidFrac = maxFluid == 0 ? 0f : (float) fluid / maxFluid;
        label(g, Component.translatable("gui.nerospace.quarry.fluid", fluid), 8, 106, 0xFFB9D7FF);
        fluidGauge(g, 96, 107, 72, 3, fluidFrac, FLUID);
        this.fluidWindow.sample(gameTick(), fluid);
        gaugeTooltip(96, 107, 72, 3, lines -> GaugeTooltips.tank(lines, GaugeTooltips.tr("quarry_fluid"), null,
                fluid, maxFluid, this.fluidWindow.perTick()));
    }
}
