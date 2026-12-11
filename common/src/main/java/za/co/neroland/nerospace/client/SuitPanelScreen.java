package za.co.neroland.nerospace.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.network.ModNetwork;
import za.co.neroland.nerospace.network.SuitPulsePayload;
import za.co.neroland.nerospace.network.SuitTogglePayload;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitLoadout;
import za.co.neroland.nerospace.suit.SuitModuleInfo;
import za.co.neroland.nerospace.suit.SuitPiece;
import za.co.neroland.nerospace.suit.SuitPieceItem;
import za.co.neroland.nerospace.suit.SuitStacks;

/**
 * The Suit Panel (opened with its rebindable key): every installed module of each worn Pathfinder piece with an
 * on/off button, plus "Pulse" for a fitted Survey Scanner. Toggling only, never installing: each press sends a
 * {@link SuitTogglePayload} and the server decides; the labels follow the worn items' synced loadout.
 */
public class SuitPanelScreen extends Screen {

    private static final int ACCENT = 0xFF54D46A;
    private static final int LABEL = 0xFFCFE7FF;
    private static final int HEADER = 0xFFF0C850;
    private static final int W = 220;
    private static final int ROW = 18;
    private static final int BUTTON_W = 50;

    /** The panel backdrop ({@code textures/gui/suit_panel.png}, 256x64): a 3-slice column, 236 wide. */
    private static final Identifier PANEL =
            Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/suit_panel.png");
    private static final int PANEL_W = 236;
    private static final int PANEL_PAD = 8;
    /** Top cap (title band) at v 0, 24 high; the tiling middle at v 24, 18 high; the bottom cap at v 42, 8 high. */
    private static final int PANEL_TOP_H = 24;
    private static final int PANEL_MID_V = 24;
    private static final int PANEL_MID_H = 18;
    private static final int PANEL_BOTTOM_V = 42;
    private static final int PANEL_BOTTOM_H = 8;

    private static final SuitPiece[] PIECES = {SuitPiece.HELMET, SuitPiece.CHEST, SuitPiece.LEGS, SuitPiece.BOOTS};

    /** One toggle button and the module it drives. */
    private record Toggle(SpaceButton button, SuitPiece piece, int index) {
    }

    private final List<Toggle> toggles = new ArrayList<>();
    /** The worn modules the widgets were built for; a change rebuilds them. */
    private String builtFor = "";

    public SuitPanelScreen() {
        super(Component.translatable("gui.nerospace.suit_panel.title"));
    }

    @Override
    protected void init() {
        this.toggles.clear();
        Player player = Minecraft.getInstance().player;
        this.builtFor = player == null ? "" : signature(player);
        int left = (this.width - W) / 2;
        int rows = 2;
        if (player != null) {
            for (SuitPiece piece : PIECES) {
                SuitLoadout loadout = worn(player, piece);
                if (loadout != null && !loadout.modules().isEmpty()) {
                    rows += 1 + loadout.modules().size() + (piece == SuitPiece.HELMET
                            && loadout.hasModule(SuitIds.SURVEY_SCANNER) ? 1 : 0);
                }
            }
        }
        int y = Math.max(8, (this.height - rows * ROW) / 2);
        // The backdrop first, so every label and button draws over it.
        //? if >=26.4 {
        addRenderableWidget(new Backdrop(left - PANEL_PAD, y - PANEL_PAD, PANEL_W, rows * ROW + 2 * PANEL_PAD));
        //?} else {
        /*addRenderableOnly(new Backdrop(left - PANEL_PAD, y - PANEL_PAD, PANEL_W, rows * ROW + 2 * PANEL_PAD));
        *///?}
        addRenderableWidget(label(left, y, W, 12, this.title, ACCENT));
        y += ROW;
        boolean any = false;
        if (player != null) {
            for (SuitPiece piece : PIECES) {
                SuitLoadout loadout = worn(player, piece);
                if (loadout == null || loadout.modules().isEmpty()) {
                    continue;
                }
                any = true;
                addRenderableWidget(label(left, y, W, 12,
                        Component.translatable("gui.nerospace.suit_panel.piece." + piece.id), HEADER));
                y += ROW;
                List<String> modules = loadout.modules();
                for (int i = 0; i < modules.size(); i++) {
                    StringWidget name = addRenderableWidget(label(left + 8, y + 2, W - BUTTON_W - 12, 12,
                            moduleName(modules.get(i)), LABEL));
                    final int index = i;
                    SpaceButton button = new SpaceButton(left + W - BUTTON_W, y, BUTTON_W, 16,
                            stateLabel(loadout.toggleOn(i)), ACCENT, b -> toggle(piece, index));
                    // Hovering the module's name or its switch explains it, with the same text as the item.
                    if (SuitModuleInfo.described(modules.get(i))) {
                        Component help = SuitModuleInfo.joined(modules.get(i));
                        name.setTooltip(Tooltip.create(help));
                        button.setTooltip(Tooltip.create(help));
                    }
                    addRenderableWidget(button);
                    this.toggles.add(new Toggle(button, piece, index));
                    y += ROW;
                }
                if (piece == SuitPiece.HELMET && loadout.hasModule(SuitIds.SURVEY_SCANNER)) {
                    addRenderableWidget(new SpaceButton(left + 8, y, W - 8, 16,
                            Component.translatable("gui.nerospace.suit_panel.pulse"), ACCENT,
                            b -> ModNetwork.sendToServer(SuitPulsePayload.INSTANCE)));
                    y += ROW;
                }
            }
        }
        if (!any) {
            addRenderableWidget(label(left, y, W, 12,
                    Component.translatable("gui.nerospace.suit_panel.empty"), LABEL));
        }
    }

    @Override
    public void tick() {
        super.tick();
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            this.onClose();
            return;
        }
        if (!signature(player).equals(this.builtFor)) {
            this.clearWidgets();
            this.init();
            return;
        }
        for (Toggle toggle : this.toggles) {
            SuitLoadout loadout = worn(player, toggle.piece());
            if (loadout != null) {
                toggle.button().setMessage(stateLabel(loadout.toggleOn(toggle.index())));
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /**
     * The panel behind the rows: drawn as a widget so it sits in the screen's own draw order on every game version.
     * Render-only (never added as a child), so it takes no clicks, focus or narration.
     */
    private static final class Backdrop extends SpaceButton {

        Backdrop(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), ACCENT, button -> { });
            this.active = false;
        }

        @Override
        protected int drawFrame(GuiGraphicsExtractor extractor) {
            int x = getX();
            int top = getY();
            int bottom = top + getHeight() - PANEL_BOTTOM_H;
            //? if >=26.4 {
            extractor.blit(GuiPipeline.TEXTURED, PANEL, x, top,
            //?} else {
            /*extractor.blit(RenderPipelines.GUI_TEXTURED, PANEL, x, top,
            *///?}
                    0.0F, 0.0F, PANEL_W, PANEL_TOP_H, 256, 64);
            for (int y = top + PANEL_TOP_H; y < bottom; y += PANEL_MID_H) {
                int h = Math.min(PANEL_MID_H, bottom - y);
                //? if >=26.4 {
                extractor.blit(GuiPipeline.TEXTURED, PANEL, x, y,
                //?} else {
                /*extractor.blit(RenderPipelines.GUI_TEXTURED, PANEL, x, y,
                *///?}
                        0.0F, (float) PANEL_MID_V, PANEL_W, h, 256, 64);
            }
            //? if >=26.4 {
            extractor.blit(GuiPipeline.TEXTURED, PANEL, x, bottom,
            //?} else {
            /*extractor.blit(RenderPipelines.GUI_TEXTURED, PANEL, x, bottom,
            *///?}
                    0.0F, (float) PANEL_BOTTOM_V, PANEL_W, PANEL_BOTTOM_H, 256, 64);
            return 0xFFFFFFFF;
        }
    }

    private void toggle(SuitPiece piece, int index) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        SuitLoadout loadout = worn(player, piece);
        if (loadout == null || index >= loadout.modules().size()) {
            return;
        }
        ModNetwork.sendToServer(new SuitTogglePayload(piece.ordinal(), index, !loadout.toggleOn(index)));
    }

    /** A static text line in {@code rgb} (a component style, which every supported version keeps). */
    private StringWidget label(int x, int y, int w, int h, Component text, int rgb) {
        return new StringWidget(x, y, w, h,
                text.copy().withStyle(style -> style.withColor(TextColor.fromRgb(rgb & 0xFFFFFF))), this.font);
    }

    private static Component stateLabel(boolean on) {
        return on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
    }

    /** {@code nerospace:jump_jet} reads as its item name; an unknown id falls back to itself. */
    static Component moduleName(String id) {
        int colon = id.indexOf(':');
        String key = colon < 0 ? "item.minecraft." + id : "item." + id.substring(0, colon) + "." + id.substring(colon + 1);
        return Component.translatableWithFallback(key, id);
    }

    /** True when any armour slot holds a Pathfinder piece. */
    public static boolean wearsAnySuitPiece(Player player) {
        for (SuitPiece piece : PIECES) {
            if (worn(player, piece) != null) {
                return true;
            }
        }
        return false;
    }

    /** The loadout of the Pathfinder piece worn in {@code piece}'s slot, or null when that slot holds none. */
    static SuitLoadout worn(Player player, SuitPiece piece) {
        ItemStack stack = player.getItemBySlot(slot(piece));
        if (stack.getItem() instanceof SuitPieceItem item && item.piece() == piece) {
            return SuitStacks.loadout(stack);
        }
        return null;
    }

    static EquipmentSlot slot(SuitPiece piece) {
        return switch (piece) {
            case HELMET -> EquipmentSlot.HEAD;
            case CHEST -> EquipmentSlot.CHEST;
            case LEGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
        };
    }

    private static String signature(Player player) {
        StringBuilder out = new StringBuilder();
        for (SuitPiece piece : PIECES) {
            SuitLoadout loadout = worn(player, piece);
            out.append(piece.ordinal()).append('=').append(loadout == null ? "-" : String.join(",", loadout.modules()))
                    .append(';');
        }
        return out.toString();
    }
}
