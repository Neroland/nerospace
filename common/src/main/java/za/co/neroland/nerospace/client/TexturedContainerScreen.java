package za.co.neroland.nerospace.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

import za.co.neroland.nerolandcore.client.UpgradeSlotTooltip;

/**
 * Base class for Nerospace machine screens ("spacified"). Draws a sci-fi hull panel (256x256 PNG at
 * {@code assets/nerospace/textures/gui/<name>.png}, top-left {@code imageWidth x imageHeight} = the
 * panel) and themes the title/inventory labels for a dark background. Subclasses draw their
 * gauges/readouts in {@link #extractForeground} and may use the gauge/label helpers. 26.1 renders
 * container screens via {@code extract*(GuiGraphicsExtractor, ...)}: the panel is blitted in
 * {@link #extractContents}, custom drawing on top.
 */
public abstract class TexturedContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {

    /** Shared sci-fi palette. */
    protected static final int INK = 0xFF05080D;       // near-black trough border
    protected static final int TROUGH = 0xFF0B1119;    // gauge backing
    protected static final int TITLE = 0xFFD6ECFF;     // bright label
    protected static final int SUBTLE = 0xFF8DA0B4;    // dim label

    private final Identifier background;
    /** Machine accent colour (ARGB). */
    protected final int accent;
    /** The hovered gauge's tooltip lines for this frame (filled by {@link #gaugeTooltip}). */
    private final List<Component> gaugeLines = new ArrayList<>();
    private int gaugeMouseX = Integer.MIN_VALUE;
    private int gaugeMouseY = Integer.MIN_VALUE;

    protected TexturedContainerScreen(T menu, Inventory playerInventory, Component title, Identifier background,
                                      int accent, int width, int height) {
        //? if >=26.1 {
        super(menu, playerInventory, title, width, height);
        //?} else {
        /*super(menu, playerInventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
        *///?}
        this.background = background;
        this.accent = accent;
    }

    //? if >=26.4 {
    @Override
    public void extractContents(GuiGraphicsExtractor extractor) {
        extractContents(extractor, extractor.mouseX(), extractor.mouseY(), extractor.partialTicks());
    }

    // 26.4 passes only the extractor; subclasses keep overriding this four-argument form.
    public void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        drawPanel(extractor);
        super.extractContents(extractor);
        beginGauges(mouseX, mouseY);
        extractForeground(extractor);
        emitGaugeTooltip(extractor);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        drawPanel(extractor);
        super.extractContents(extractor, mouseX, mouseY, partialTick);
        beginGauges(mouseX, mouseY);
        extractForeground(extractor);
        emitGaugeTooltip(extractor);
    }
    *///?} else {
    /*// Before 26.1: the panel is the container background (renderBg) and render() does not draw the hovered-slot
    // tooltip by itself. extractContents keeps the 26.x contract (everything but the tooltip) so subclasses
    // override it unchanged.
    @Override
    public void render(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        extractContents(extractor, mouseX, mouseY, partialTick);
        this.renderTooltip(extractor, mouseX, mouseY);
    }

    public void extractContents(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        super.render(extractor, mouseX, mouseY, partialTick);
        beginGauges(mouseX, mouseY);
        extractForeground(extractor);
        emitGaugeTooltip(extractor);
    }

    @Override
    protected void renderBg(GuiGraphicsExtractor extractor, float partialTick, int mouseX, int mouseY) {
        drawPanel(extractor);
    }
    *///?}

    /**
     * Draws the screen's backing panel. Default blits the {@code background} PNG (top-left
     * {@code imageWidth x imageHeight} of a 256x256 sheet); subclasses that want a fully procedural hull
     * (no texture asset) override this and paint with {@code fill}s.
     */
    protected void drawPanel(GuiGraphicsExtractor extractor) {
        //? if >=26.4 {
        extractor.blit(GuiPipeline.TEXTURED, this.background, this.leftPos, this.topPos,
        //?} else {
        /*extractor.blit(RenderPipelines.GUI_TEXTURED, this.background, this.leftPos, this.topPos,
        *///?}
                0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
    }

    /** Subclass hook: draw gauges + readouts on top of the panel (absolute coords via leftPos/topPos). */
    protected void extractForeground(GuiGraphicsExtractor extractor) {
    }

    // --- Gauge hover tooltips ----------------------------------------------

    private void beginGauges(int mouseX, int mouseY) {
        this.gaugeMouseX = mouseX;
        this.gaugeMouseY = mouseY;
        this.gaugeLines.clear();
    }

    private void emitGaugeTooltip(GuiGraphicsExtractor extractor) {
        if (!this.gaugeLines.isEmpty()) {
            GaugeTooltips.show(extractor, this.font,
                    GaugeTooltips.wrap(this.font, this.gaugeLines, GaugeTooltips.wrapWidth(this.width)),
                    this.gaugeMouseX, this.gaugeMouseY);
            this.gaugeLines.clear();
        } else {
            // No gauge hovered: an empty module/upgrade slot explains what it accepts (Core's HintedSlot).
            UpgradeSlotTooltip.show(extractor, this.font, upgradeHintSlot(), this.gaugeMouseX, this.gaugeMouseY);
        }
    }

    /** True when the mouse is over the panel-relative gauge rect (its 1px border included). */
    protected final boolean gaugeHovered(int dx, int dy, int w, int h) {
        int mx = this.gaugeMouseX - this.leftPos;
        int my = this.gaugeMouseY - this.topPos;
        return mx >= dx - 1 && mx < dx + w + 1 && my >= dy - 1 && my < dy + h + 1;
    }

    /**
     * Registers a hover tooltip for a gauge drawn this frame at a panel-relative rect; {@code builder}
     * runs only when the mouse is over it (first hovered gauge wins). Call from {@link #extractForeground}.
     */
    protected final void gaugeTooltip(int dx, int dy, int w, int h, Consumer<List<Component>> builder) {
        if (this.gaugeLines.isEmpty() && gaugeHovered(dx, dy, w, h)) {
            builder.accept(this.gaugeLines);
        }
    }

    /** The client game tick for gauge rate windows (0 without a level). */
    protected final long gameTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }

    //? if >=26.4 {
    @Override
    protected void extractLabels(GuiGraphicsExtractor extractor) {
        extractLabels(extractor, extractor.mouseX(), extractor.mouseY());
    }

    protected void extractLabels(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
    //?} else {
    /*@Override
    protected void extractLabels(GuiGraphicsExtractor extractor, int mouseX, int mouseY) {
    *///?}
        extractor.text(this.font, this.title, this.titleLabelX, this.titleLabelY, TITLE, false);
        extractor.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, SUBTLE, false);
    }

    // --- Drawing helpers (panel-relative dx/dy) -----------------------------

    /** A horizontal gauge: dark trough with an accent fill {@code frac} (0..1) of its width. */
    protected void hGauge(GuiGraphicsExtractor g, int dx, int dy, int w, int h, float frac, int fill) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, INK);
        g.fill(x, y, x + w, y + h, TROUGH);
        int fw = Math.max(0, Math.min(w, Math.round(w * frac)));
        if (fw > 0) {
            g.fill(x, y, x + fw, y + h, fill);
            g.fill(x, y, x + fw, y + 1, 0x55FFFFFF); // top sheen
        }
    }

    /**
     * A segmented gauge: the trough divided into ticked cells with an animated leading edge — energy
     * buffers read at a glance, exact values stay on the labels.
     */
    protected void segGauge(GuiGraphicsExtractor g, int dx, int dy, int w, int h, float frac, int fill) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, INK);
        g.fill(x, y, x + w, y + h, TROUGH);
        int segments = Math.max(4, w / 10);
        int segW = w / segments;
        int fw = Math.max(0, Math.min(w, Math.round(w * frac)));
        for (int s = 0; s < segments; s++) {
            int sx = x + s * segW;
            int sw = (s == segments - 1) ? (x + w - sx) : segW - 1; // 1px tick gap between cells
            int lit = Math.max(0, Math.min(sw, fw - s * segW));
            if (lit > 0) {
                g.fill(sx, y, sx + lit, y + h, fill);
                g.fill(sx, y, sx + lit, y + 1, 0x55FFFFFF);
            }
        }
        if (fw > 0 && fw < w) {
            long time = System.currentTimeMillis() / 250L;
            if ((time & 1L) == 0L) {
                g.fill(x + fw - 1, y, x + fw, y + h, 0xAAFFFFFF);
            }
        }
    }

    /**
     * A liquid gauge: two-tone wave fill so tank contents read as FLUID, not paint — pass the content
     * colour (fuel amber, O₂ cyan, water blue, meltwater frost).
     */
    protected void fluidGauge(GuiGraphicsExtractor g, int dx, int dy, int w, int h, float frac, int fill) {
        int x = this.leftPos + dx;
        int y = this.topPos + dy;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, INK);
        g.fill(x, y, x + w, y + h, TROUGH);
        int fw = Math.max(0, Math.min(w, Math.round(w * frac)));
        if (fw <= 0) {
            return;
        }
        int dark = darken(fill);
        long t = System.currentTimeMillis() / 200L;
        for (int px = 0; px < fw; px++) {
            boolean crest = ((px + t) / 3L) % 2L == 0L;
            g.fill(x + px, y, x + px + 1, y + h, crest ? fill : dark);
        }
        g.fill(x, y, x + fw, y + 1, 0x66FFFFFF);           // meniscus sheen
        g.fill(x + fw - 1, y, x + fw, y + h, 0x88FFFFFF);  // surface line
    }

    private static int darken(int argb) {
        int r = (int) (((argb >> 16) & 0xFF) * 0.72F);
        int gg = (int) (((argb >> 8) & 0xFF) * 0.72F);
        int b = (int) ((argb & 0xFF) * 0.72F);
        return (argb & 0xFF000000) | (r << 16) | (gg << 8) | b;
    }

    /**
     * A brief notice (e.g. "can't select: …"): a small amber banner centred above the panel, or inside the top of
     * the panel when the screen leaves no room above it.
     */
    protected void drawNotice(GuiGraphicsExtractor g, Component text) {
        int w = Math.min(this.imageWidth + 40, this.font.width(text) + 8);
        int x = this.leftPos + (this.imageWidth - w) / 2;
        int y = this.topPos >= 14 ? this.topPos - 14 : this.topPos + 3;
        g.fill(x - 1, y - 1, x + w + 1, y + 12, 0xFFF0A83C);
        g.fill(x, y, x + w, y + 11, 0xF0140C04);
        g.centeredText(this.font, text, x + w / 2, y + 2, 0xFFFFD9A0);
    }

    /** Left-aligned label text at a panel-relative position. */
    protected void label(GuiGraphicsExtractor g, Component text, int dx, int dy, int color) {
        g.text(this.font, text, this.leftPos + dx, this.topPos + dy, color, false);
    }

    /** Centred label text within {@code [dx, dx+width)}. */
    protected void labelCentered(GuiGraphicsExtractor g, Component text, int dx, int width, int dy, int color) {
        g.centeredText(this.font, text, this.leftPos + dx + width / 2, this.topPos + dy, color);
    }

    /** The slot under the mouse, for the upgrade slot hint (26.4 keeps it behind a slot widget). */
    private Slot upgradeHintSlot() {
        //? if >=26.4 {
        net.minecraft.client.gui.components.inventory.SlotWidget widget = getHoveredSlot();
        return widget == null ? null : widget.slot();
        //?} else {
        /*return this.hoveredSlot;
        *///?}
    }
}
