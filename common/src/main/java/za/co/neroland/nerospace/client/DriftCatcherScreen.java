package za.co.neroland.nerospace.client;

import java.util.Locale;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.menu.DriftCatcherMenu;
import za.co.neroland.nerospace.world.planet.belt.DriftCatcherBlockEntity;

/** Screen of the Drift Catcher: the power gauge, what it is doing, and the nine slots it fills. */
public class DriftCatcherScreen extends TexturedContainerScreen<DriftCatcherMenu> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/drift_catcher.png");
    private static final int ACCENT = 0xFFE8A13C;

    private final GaugeMath.RateWindow energyWindow = new GaugeMath.RateWindow();

    public DriftCatcherScreen(DriftCatcherMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, TEXTURE, ACCENT, 176, 166);
        this.titleLabelX = 10;
        this.inventoryLabelX = 10;
        this.inventoryLabelY = 74;
    }

    @Override
    protected void extractForeground(GuiGraphicsExtractor g) {
        int energy = this.menu.energy();
        int max = DriftCatcherBlockEntity.ENERGY_CAPACITY;
        label(g, Component.translatable("gui.nerospace.machine.power", energy * 100L / max), 8, 20, 0xFFFFE2BD);
        segGauge(g, 8, 31, 160, 6, (float) energy / max, ACCENT);
        this.energyWindow.sample(gameTick(), energy);
        gaugeTooltip(8, 31, 160, 6, lines -> GaugeTooltips.energy(lines, energy, max, this.energyWindow.perTick(), -1, -1));
        DriftCatcherBlockEntity.Status status = this.menu.status();
        int colour = switch (status) {
            case PULLING -> 0xFF9CF0C0;
            case IDLE -> 0xFFB9C4D0;
            case NO_POWER, FULL -> 0xFFFF6A5E;
        };
        label(g, Component.translatable("gui.nerospace.drift_catcher." + status.name().toLowerCase(Locale.ROOT)),
                8, 41, colour);
    }
}
