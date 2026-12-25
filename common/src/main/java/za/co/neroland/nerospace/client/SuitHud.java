package za.co.neroland.nerospace.client;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ui.HudLayout;
import za.co.neroland.nerospace.config.NerospaceConfig;
import za.co.neroland.nerospace.network.SuitStatusPayload;
import za.co.neroland.nerospace.suit.SuitFlightMath;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitLoadout;
import za.co.neroland.nerospace.suit.SuitPiece;

/**
 * The Pathfinder Suit part of the {@link OxygenHud}: the suit energy bar under the O₂ bar, and left of the hotbar
 * (clear of the off-hand slot) the frame badge ({@code MK III}), one icon per installed module (bright when on,
 * dim when off) and, while flying, a small block with thrust heat, height above ground and local gravity. Energy,
 * heat and gravity come from the server's {@link SuitStatusPayload}; frame and modules from the synced worn items.
 * {@code hud.suitScale} scales the bar and the icons (text stays at the GUI font size).
 *
 * <p>The icons are {@code textures/gui/suit_hud.png}: one 8x8 cell per module id in the order of
 * {@link SuitIds}' module list, then one cell for a module this build does not know.</p>
 */
final class SuitHud {

    private static final int INK = 0xFF05080D;
    private static final int TROUGH = 0xFF0B1119;
    private static final int ENERGY = 0xFF8CE05A;
    private static final int ENERGY_LOW = 0xFFE0A040;
    private static final int LABEL = 0xFFCFE7FF;
    private static final int HOT = 0xFFF07830;
    private static final int[] FRAME_TINT = {0xFF96AAB4, 0xFFE07850, 0xFFB8C8D8, 0xFFB088F0};
    private static final Identifier ICONS =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/suit_hud.png");
    private static final int ICON_CELL = 8;
    /** The sheet's cell order; the cell after the last id is the "unknown module" icon. */
    private static final String[] ICON_ORDER = {SuitIds.LIFE_SUPPORT_TANK, SuitIds.O2_RECLAIMER, SuitIds.POWER_CELL,
            SuitIds.SOLAR_SKIN, SuitIds.KINETIC_SHIELD, SuitIds.JUMP_JET, SuitIds.FLIGHT_HARNESS,
            SuitIds.EVA_THRUSTERS, SuitIds.HARDPOINT, SuitIds.TOOL_LINK, SuitIds.NIGHT_VISOR, SuitIds.SURVEY_SCANNER,
            SuitIds.SPORE_FILTER, SuitIds.UPLINK_VISOR, SuitIds.STRIDE_SERVOS, SuitIds.LEAP_SERVOS,
            SuitIds.SHOCK_ABSORBERS, SuitIds.MAG_CLAMPS, SuitIds.GLIDE_FINS,
            SuitIds.MAG_BOOTS, SuitIds.MANOEUVRING_THRUSTER, SuitIds.RAD_GAUGE};
    private static final int ICON_SHEET_W = (ICON_ORDER.length + 1) * ICON_CELL;
    /** Icon tints: full colour when the module is on, a dim translucent grey-blue when it is off. */
    private static final int ICON_ON = 0xFFFFFFFF;
    private static final int ICON_OFF = 0x707A8696;
    private static final SuitPiece[] PIECES = {SuitPiece.HELMET, SuitPiece.CHEST, SuitPiece.LEGS, SuitPiece.BOOTS};

    private SuitHud() {
    }

    /**
     * @param x       the oxygen icon's x ({@link HudLayout#anchorX})
     * @param y       the oxygen icon's y ({@link HudLayout#anchorY})
     * @param o2Shown whether the O₂ bar is drawn this frame (the energy bar then sits under it)
     */
    static void render(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, int x, int y, boolean o2Shown) {
        SuitLoadout chest = SuitPanelScreen.worn(player, SuitPiece.CHEST);
        if (chest == null) {
            return;
        }
        double scale = NerospaceConfig.hudSuitScale();
        SuitStatusPayload status = ClientSuit.status();
        boolean live = ClientSuit.active();
        if (NerospaceConfig.hudSuitEnergyBar() && live) {
            int h = Math.max(2, (int) Math.round(3 * scale));
            int bx = HudLayout.barX(x);
            int by = o2Shown ? HudLayout.barY(y) + HudLayout.BAR_H + 2 : HudLayout.barY(y);
            by = Math.min(by, g.guiHeight() - h - 1);
            float frac = ClientSuit.energyFraction();
            g.fill(bx - 1, by - 1, bx + HudLayout.BAR_W + 1, by + h + 1, INK);
            g.fill(bx, by, bx + HudLayout.BAR_W, by + h, TROUGH);
            int fw = Math.round(HudLayout.BAR_W * frac);
            if (fw > 0) {
                g.fill(bx, by, bx + fw, by + h, frac > 0.2F ? ENERGY : ENERGY_LOW);
            }
        }
        // Left of the hotbar, right edge clear of the off-hand slot; rows stack upward from the hotbar's bottom.
        int right = g.guiWidth() / 2 - 91 - 32;
        int bottom = g.guiHeight() - 12;
        int frame = Math.max(0, Math.min(FRAME_TINT.length - 1, chest.frame()));
        Component badge = Component.translatable("hud.nerospace.suit_frame.mk" + (frame + 1));
        int badgeW = mc.font.width(badge);
        int size = Math.max(4, (int) Math.round(ICON_CELL * scale));
        int count = 0;
        if (NerospaceConfig.hudSuitModuleIcons()) {
            for (SuitPiece piece : PIECES) {
                SuitLoadout loadout = SuitPanelScreen.worn(player, piece);
                if (loadout != null) {
                    count += loadout.modules().size();
                }
            }
        }
        int rowW = badgeW + (count > 0 ? 4 + count * (size + 2) : 0);
        int left = Math.max(2, right - rowW);
        g.text(mc.font, badge, left, bottom, FRAME_TINT[frame], true);
        if (count > 0) {
            int sx = left + badgeW + 4;
            int sy = bottom + 4 - size / 2;
            for (SuitPiece piece : PIECES) {
                SuitLoadout loadout = SuitPanelScreen.worn(player, piece);
                if (loadout == null) {
                    continue;
                }
                for (int i = 0; i < loadout.modules().size(); i++) {
                    boolean on = loadout.toggleOn(i);
                    g.fill(sx - 1, sy - 1, sx + size + 1, sy + size + 1, INK);
                    g.fill(sx, sy, sx + size, sy + size, TROUGH);
                    icon(g, loadout.modules().get(i), sx, sy, size, on ? ICON_ON : ICON_OFF);
                    sx += size + 2;
                }
            }
        }
        if (live && flying(status.mode())) {
            int line = bottom - HudLayout.LINE_PITCH;
            int heatPct = Math.round(status.heat() * 100.0F / 255.0F);
            g.text(mc.font, Component.translatable("hud.nerospace.suit_flight.heat", heatPct), left, line,
                    heatPct >= 70 ? HOT : LABEL, true);
            line -= HudLayout.LINE_PITCH;
            g.text(mc.font, Component.translatable("hud.nerospace.suit_flight.height", heightAboveGround(player)), left,
                    line, LABEL, true);
            line -= HudLayout.LINE_PITCH;
            g.text(mc.font, Component.translatable("hud.nerospace.suit_flight.gravity",
                    String.format(Locale.ROOT, "%.2f", ClientSuit.gravity())), left, line, LABEL, true);
        }
    }

    /** Hover, cruise, boost and the failsafe descent all show the flight block. */
    static boolean flying(int mode) {
        return mode == SuitFlightMath.Mode.HOVER.ordinal() || mode == SuitFlightMath.Mode.CRUISE.ordinal()
                || mode == SuitFlightMath.Mode.BOOST.ordinal() || mode == SuitFlightMath.Mode.FAILSAFE.ordinal();
    }

    /** The module's cell on the icon sheet; an id this build does not know gets the last cell. */
    static int iconIndex(String id) {
        for (int i = 0; i < ICON_ORDER.length; i++) {
            if (ICON_ORDER[i].equals(id)) {
                return i;
            }
        }
        return ICON_ORDER.length;
    }

    /** Blits the module's 8x8 icon scaled to {@code size}, tinted with {@code argb} (the glyph sheet's blit). */
    private static void icon(GuiGraphicsExtractor g, String id, int x, int y, int size, int argb) {
        int u = iconIndex(id) * ICON_CELL;
        //? if >=26.4 {
        g.blit(GuiPipeline.TEXTURED, ICONS, x, y, u, 0, size, size, ICON_CELL, ICON_CELL, ICON_SHEET_W,
                ICON_CELL, argb);
        //?} else if >=1.21.2 {
        /*g.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, u, 0, size, size, ICON_CELL, ICON_CELL, ICON_SHEET_W,
                ICON_CELL, argb);
        *///?} else {
        /*// 1.21.1 blit has no tint argument: the tint is the shader colour around the draw.
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255.0F,
                ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, ((argb >>> 24) & 0xFF) / 255.0F);
        g.blit(ICONS, x, y, size, size, u, 0, ICON_CELL, ICON_CELL, ICON_SHEET_W, ICON_CELL);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        *///?}
    }

    private static int heightAboveGround(LocalPlayer player) {
        BlockPos pos = player.blockPosition();
        if (!player.level().hasChunkAt(pos)) {
            return 0;
        }
        int ground = player.level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        return Math.max(0, (int) Math.floor(player.getY() - ground));
    }
}
