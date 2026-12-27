package za.co.neroland.nerospace.client;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.menu.FuelDepotMenu;
import za.co.neroland.nerospace.world.station.shipyard.FuelDepotTankBlockEntity;

/** Screen of a Fuel Depot: the shared fuel, how many tanks hold it, and whether it is filling a rocket. */
public class FuelDepotScreen extends TexturedContainerScreen<FuelDepotMenu> {

    private static final Identifier NO_TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/fuel_depot.png");
    private static final int ACCENT = 0xFFF0C030;
    private static final int HEADER = 0xFF2E2A14;
    private static final int OWN = FuelDepotTankBlockEntity.SIZE;

    private final GaugeMath.RateWindow fuelWindow = new GaugeMath.RateWindow();

    public FuelDepotScreen(FuelDepotMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, NO_TEXTURE, ACCENT, 176, 166);
        this.titleLabelX = 8;
        this.titleLabelY = 4;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 74;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("gui.nerospace.fuel_depot." + key, args);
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
        int fuel = this.menu.fuel();
        int capacity = this.menu.capacity();
        label(g, tr("tanks", this.menu.tanks()), 8, 20, TITLE);
        fluidGauge(g, 9, 32, 158, 14, capacity <= 0 ? 0.0F : (float) fuel / capacity, ACCENT);
        this.fuelWindow.sample(gameTick(), fuel);
        gaugeTooltip(9, 32, 158, 14, lines -> GaugeTooltips.tank(lines, GaugeTooltips.tr("fuel_tank"),
                Component.translatable("block.nerospace.rocket_fuel"), fuel, capacity, this.fuelWindow.perTick()));
        label(g, Component.literal(fuel + " / " + capacity + " mB"), 8, 51, 0xFFFFE9B0);
        FuelDepotTankBlockEntity.Status status = this.menu.status();
        int colour = switch (status) {
            case REFUELLING -> 0xFF9CF0C0;
            case NO_STATION_POWER -> 0xFFFF6A5E;
            default -> SUBTLE;
        };
        label(g, tr("status." + status.name().toLowerCase(Locale.ROOT)), 8, 62, colour);
    }
}
