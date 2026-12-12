package za.co.neroland.nerospace.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.machine.bore.TunnelBoreBlockEntity;
import za.co.neroland.nerospace.machine.bore.TunnelBoreMenu;
import za.co.neroland.nerospace.machine.quarry.MinerTier;

/**
 * Screen for the Tunnel Bore: a power gauge, the bore's status, how far the tunnel has got and the
 * fluid-buffer gauge, around the frame casing socket, the module sockets and the output slots (the quarry's
 * layout). Sockets the bore's tier does not open are shaded.
 */
public class TunnelBoreScreen extends TexturedContainerScreen<TunnelBoreMenu> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/tunnel_bore.png");
    private static final int ACCENT = MinerTier.TIER_1.accentColor();
    private static final int FLUID = 0xFF4FA8FF;
    private static final int CLOSED_SOCKET = 0xC0101820;

    private final GaugeMath.RateWindow energyWindow = new GaugeMath.RateWindow();
    private final GaugeMath.RateWindow fluidWindow = new GaugeMath.RateWindow();

    public TunnelBoreScreen(TunnelBoreMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, TEXTURE, ACCENT, 176, 210);
        this.titleLabelX = 8;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 116;
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        // Shade the module sockets this tier does not open.
        int open = this.menu.openModuleSlots();
        for (int i = open; i < TunnelBoreBlockEntity.MODULE_SLOTS; i++) {
            int x = this.leftPos + TunnelBoreMenu.MODULE_X + i * 18;
            int y = this.topPos + TunnelBoreMenu.SLOT_ROW_Y;
            g.fill(x - 1, y - 1, x + 17, y + 17, CLOSED_SOCKET);
        }

        int energy = this.menu.getEnergy();
        int maxEnergy = this.menu.getMaxEnergy();
        float energyFrac = maxEnergy == 0 ? 0f : (float) energy / maxEnergy;
        int pct = maxEnergy == 0 ? 0 : energy * 100 / maxEnergy;

        label(g, Component.translatable("gui.nerospace.machine.power", pct), 8, 80, TITLE);
        Component depthLine = Component.translatable("gui.nerospace.tunnel_bore.depth",
                this.menu.getDepth(), this.menu.getMaxLength());
        label(g, depthLine, 168 - this.font.width(depthLine), 80, SUBTLE);
        segGauge(g, 8, 90, 160, 3, energyFrac, ACCENT);
        long stored = this.menu.energyStored();
        this.energyWindow.sample(gameTick(), stored);
        gaugeTooltip(8, 90, 160, 3, lines -> GaugeTooltips.energy(lines, stored,
                TunnelBoreBlockEntity.ENERGY_BUFFER, this.energyWindow.perTick(), -1, -1));

        TunnelBoreBlockEntity.Status status = this.menu.getStatus();
        Component statusLine = switch (status) {
            case WRONG_PLANET -> Component.translatable("gui.nerospace.tunnel_bore.status.wrong_planet",
                    this.menu.requiredTier());
            case NEED_MATERIAL -> Component.translatable("gui.nerospace.tunnel_bore.status.need_material",
                    this.menu.frameCells());
            default -> Component.translatable("gui.nerospace.tunnel_bore.status."
                    + status.name().toLowerCase(java.util.Locale.ROOT));
        };
        label(g, statusLine, 8, 97, SUBTLE);

        int fluid = this.menu.getFluid();
        int maxFluid = this.menu.getMaxFluid();
        float fluidFrac = maxFluid == 0 ? 0f : (float) fluid / maxFluid;
        label(g, Component.translatable("gui.nerospace.quarry.fluid", fluid), 8, 106, 0xFFB9D7FF);
        fluidGauge(g, 96, 107, 72, 3, fluidFrac, FLUID);
        this.fluidWindow.sample(gameTick(), fluid);
        gaugeTooltip(96, 107, 72, 3, lines -> GaugeTooltips.tank(lines, GaugeTooltips.tr("tunnel_bore_fluid"), null,
                fluid, maxFluid, this.fluidWindow.perTick()));
    }
}
