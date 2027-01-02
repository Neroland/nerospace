package za.co.neroland.nerospace.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.api.Hazard;
import za.co.neroland.nerospace.client.SpaceButton;
import za.co.neroland.nerospace.rocket.GearRequirements;
import za.co.neroland.nerospace.rocket.PackingList;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.WeatherEvent;

/**
 * The rocket console's destination card ({@link RocketConsoleLayout#CARD}): title band with the world's icon, name
 * and clock, three facts (gravity, hazard, storms), the requirements list and a note. A drawing helper, not a widget:
 * the host screen owns the landing buttons, focus and clicks. Every label goes through one of the console's three
 * text rules ({@link Ink#fit}, {@link Ink#wrap2}, {@link Ink#drop}), so a long translation is cut or wrapped in its
 * own box with the full text one hover away.
 */
public final class DestinationPanel {

    public static final int HULL = 0xFF0D1119;
    public static final int SUBTLE = 0xFF8DA0B4;
    public static final int VALUE = 0xFFB9C6D4;
    public static final int GOOD = 0xFF54D46A;
    public static final int WARN = 0xFFF0A83C;
    public static final int MET_TEXT = 0xFFA9DDB3;
    public static final int UNMET_TEXT = 0xFFFFD9A0;
    public static final int DIVIDER = 0xFF1A2836;
    public static final int LOCKED_SUB = 0xFFF5C542;
    public static final int ICON_TEXTURE = 32;
    public static final int SUN_TEXTURE = 48;

    /**
     * What the card shows: the world's card data (filled from client state), its icon id, whether this is an
     * Observatory preview, its planet definition (null for Home), the gear it asks for and the rocket's tier.
     *
     * @param bring the things to pack when that list is open, or null while the requirements are shown
     * @param note  the note under the requirements, or null for none
     */
    public record Model(PlanetCardData data, String icon, boolean preview, @Nullable PlanetDefinition planet,
            List<GearRequirements.Need> needs, int rocketTier, @Nullable List<PackingList.Need> bring,
            @Nullable Component note) {
    }

    private DestinationPanel() {
    }

    /** The texture of a world's 32 px icon ({@code textures/gui/planet/<id>.png}). */
    public static Identifier iconTexture(String id) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/gui/planet/" + id + ".png");
    }

    /**
     * Blits a whole square texture of {@code textureSize} px scaled to {@code size} at {@code (x, y)}, multiplied by
     * {@code argb} (white = as painted). The tint follows {@link Glyphs#draw}'s version shim.
     */
    public static void icon(GuiGraphicsExtractor g, Identifier texture, int textureSize, int x, int y, int size,
            int argb) {
        //? if >=26.4 {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, size, size, textureSize, textureSize, textureSize,
                textureSize, argb);
        //?} else if >=1.21.2 {
        /*g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, size, size, textureSize, textureSize, textureSize,
                textureSize, argb);
        *///?} else {
        /*// 1.21.1 blit has no tint argument: the tint is the shader colour around the draw.
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255.0F,
                ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, ((argb >>> 24) & 0xFF) / 255.0F);
        g.blit(texture, x, y, size, size, 0, 0, textureSize, textureSize, textureSize, textureSize);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        *///?}
    }

    /** Draws the card for {@code m}; hover tooltips go to {@code ink}. */
    public static void draw(Ink ink, Model m) {
        GuiGraphicsExtractor g = ink.g;
        PlanetCardData d = m.data();
        int accent = PlanetAccents.of(d.dimension());
        int[] band = RocketConsoleLayout.TITLE_BAND;
        int bx = ink.left + band[0];
        int by = ink.top + band[1];
        int leftColour = mix(PlanetAccents.dark(d.dimension()), HULL, 0.35F);
        int rightColour = mix(accent, HULL, 0.78F);
        for (int i = 0; i < band[2]; i++) {
            g.fill(bx + i, by, bx + i + 1, by + band[3] - 1, mix(leftColour, rightColour, i / (float) (band[2] - 1)));
        }
        g.fill(bx, by + band[3] - 1, bx + band[2], by + band[3], accent);

        int[] ic = RocketConsoleLayout.CARD_ICON;
        icon(g, iconTexture(m.icon()), ICON_TEXTURE, ink.left + ic[0], ink.top + ic[1], ic[2], 0xFFFFFFFF);
        boolean dial = d.hasDayLength() && !m.preview();
        ink.fit(d.name(), RocketConsoleLayout.NAME_X, RocketConsoleLayout.NAME_Y,
                dial ? RocketConsoleLayout.NAME_MAX_DIAL : RocketConsoleLayout.NAME_MAX, 0xFFFFFFFF, true);
        Component sub = m.preview() ? Component.translatable("gui.nerospace.rocket.locked_tier", d.requiredTier())
                : Component.translatable("gui.nerospace.rocket.course_set");
        ink.fit(sub, RocketConsoleLayout.NAME_X, RocketConsoleLayout.SUB_Y,
                dial ? RocketConsoleLayout.SUB_MAX_DIAL : RocketConsoleLayout.SUB_MAX, m.preview() ? LOCKED_SUB : GOOD,
                false);
        if (dial) {
            int r = RocketConsoleLayout.DIAL_R;
            PlanetCard.dial(g, ink.left + RocketConsoleLayout.DIAL_CX - r, ink.top + RocketConsoleLayout.DIAL_CY - r, r,
                    d, accent);
        }

        facts(ink, m);
        int[] div = RocketConsoleLayout.DIVIDER;
        ink.g.fill(ink.left + div[0], ink.top + div[1], ink.left + div[0] + div[2], ink.top + div[1] + div[3], DIVIDER);
        if (m.bring() != null) {
            bring(ink, m.bring());
            return;
        }
        requirements(ink, m);

        if (m.note() != null) {
            int[] note = RocketConsoleLayout.NOTE;
            ink.wrap2(m.note(), note[0], note[1], note[2], SUBTLE);
        }
    }

    private static void facts(Ink ink, Model m) {
        PlanetCardData d = m.data();
        int right = RocketConsoleLayout.CARD_RIGHT;
        int y = RocketConsoleLayout.FACT_Y;
        ink.fit(Component.translatable("gui.nerospace.rocket.fact.gravity"), RocketConsoleLayout.CARD_LEFT, y,
                RocketConsoleLayout.FACT_LABEL_MAX, SUBTLE, false);
        ink.fitRight(Component.literal(String.format(Locale.ROOT, "%.2f g", d.gravity())), right, y,
                RocketConsoleLayout.FACT_VALUE_MAX, VALUE);

        y += RocketConsoleLayout.FACT_PITCH;
        ink.fit(Component.translatable("gui.nerospace.rocket.fact.hazard"), RocketConsoleLayout.CARD_LEFT, y,
                RocketConsoleLayout.FACT_LABEL_MAX, SUBTLE, false);
        Hazard hazard = m.planet() == null ? Hazard.NONE : d.hazard();
        int hazardColour = switch (hazard) {
            case HEAT -> 0xFFF0703C;
            case COLD -> 0xFF78D2F0;
            case RADIATION -> 0xFFF5C542;
            default -> GOOD;
        };
        int vx = ink.fitRight(Component.translatable("gui.nerospace.rocket.hazard."
                + hazard.name().toLowerCase(Locale.ROOT)), right, y, RocketConsoleLayout.FACT_VALUE_MAX, hazardColour);
        Glyphs.draw(ink.g, Glyphs.hazard(hazard), ink.left + vx - 11, ink.top + y, hazardColour);

        if (m.planet() != null) {
            y += RocketConsoleLayout.FACT_PITCH;
            ink.fit(Component.translatable("gui.nerospace.rocket.fact.storms"), RocketConsoleLayout.CARD_LEFT, y,
                    RocketConsoleLayout.FACT_LABEL_MAX, SUBTLE, false);
            WeatherEvent storm = m.planet().weather().event();
            Component value = storm == null || storm == WeatherEvent.NONE
                    ? Component.translatable("gui.nerospace.rocket.fact.storms.none")
                    : Component.translatable("weather.nerospace." + storm.name().toLowerCase(Locale.ROOT));
            ink.fitRight(value, right, y, RocketConsoleLayout.FACT_VALUE_MAX, VALUE);
        }
    }

    private static void requirements(Ink ink, Model m) {
        int left = RocketConsoleLayout.CARD_LEFT;
        List<GearRequirements.Need> needs = m.needs();
        if (needs.isEmpty()) {
            nothing(ink, "gui.nerospace.rocket.gear.none");
            return;
        }
        int rows = RocketConsoleLayout.REQ_ROWS;
        boolean more = needs.size() > rows;
        for (int i = 0; i < Math.min(rows, needs.size()); i++) {
            int[] row = RocketConsoleLayout.requirementRow(i);
            int y = row[1];
            if (more && i == rows - 1) {
                List<Component> rest = new ArrayList<>();
                for (int k = i; k < needs.size(); k++) {
                    rest.add(needText(needs.get(k)));
                }
                ink.fit(Component.translatable("gui.nerospace.rocket.gear.more", rest.size()),
                        RocketConsoleLayout.REQ_TEXT_X, y, RocketConsoleLayout.REQ_TEXT_MAX, SUBTLE, false);
                if (ink.hovered(row[0], row[1], row[2], row[3])) {
                    ink.tooltip(rest);
                }
                break;
            }
            GearRequirements.Need need = needs.get(i);
            Glyphs.draw(ink.g, need.met() ? Glyphs.Glyph.CHECK : Glyphs.Glyph.REQUIRED, ink.left + left, ink.top + y,
                    need.met() ? GOOD : WARN);
            Component text = needText(need);
            ink.fit(text, RocketConsoleLayout.REQ_TEXT_X, y, RocketConsoleLayout.REQ_TEXT_MAX,
                    need.met() ? MET_TEXT : UNMET_TEXT, false);
            if (ink.hovered(row[0], row[1], row[2], row[3])) {
                Component second = need.kind() == GearRequirements.Kind.TIER
                        ? Component.translatable("gui.nerospace.rocket.gear.tier.tooltip", m.rocketTier())
                        : Component.translatable(need.met() ? "gui.nerospace.rocket.gear.worn"
                                : "gui.nerospace.rocket.gear.not_worn");
                ink.tooltip(List.of(text, second.copy().withStyle(ChatFormatting.GRAY)));
            }
        }
    }

    private static void nothing(Ink ink, String key) {
        int y = RocketConsoleLayout.REQ_ROW_Y;
        Glyphs.draw(ink.g, Glyphs.Glyph.CHECK, ink.left + RocketConsoleLayout.CARD_LEFT, ink.top + y, GOOD);
        ink.fit(Component.translatable(key), RocketConsoleLayout.REQ_TEXT_X, y, RocketConsoleLayout.REQ_TEXT_MAX,
                MET_TEXT, false);
    }

    /** The things to pack, each with its reason on hover. Advice only: nothing here ever holds a launch back. */
    private static void bring(Ink ink, List<PackingList.Need> bring) {
        if (bring.isEmpty()) {
            nothing(ink, "gui.nerospace.rocket.pack.none");
            return;
        }
        for (int i = 0; i < Math.min(RocketConsoleLayout.BRING_ROWS, bring.size()); i++) {
            PackingList.Need need = bring.get(i);
            int[] row = RocketConsoleLayout.requirementRow(i);
            Glyphs.draw(ink.g, need.met() ? Glyphs.Glyph.CHECK : Glyphs.Glyph.OPTIONAL, ink.left + row[0],
                    ink.top + row[1], need.met() ? GOOD : WARN);
            boolean aboard = need.count() <= 0;
            Component text = aboard ? Component.translatable("gui.nerospace.rocket.pack.fuel.aboard")
                    : need.count() == 1 ? Component.translatable(need.kind().nameKey())
                    : Component.translatable("gui.nerospace.rocket.pack.count", need.count(),
                            Component.translatable(need.kind().nameKey()));
            ink.fit(text, RocketConsoleLayout.REQ_TEXT_X, row[1], RocketConsoleLayout.REQ_TEXT_MAX,
                    need.met() ? MET_TEXT : UNMET_TEXT, false);
            if (ink.hovered(row[0], row[1], row[2], row[3])) {
                List<Component> lines = new ArrayList<>();
                lines.add(text);
                lines.add(Component.translatable(aboard ? "gui.nerospace.rocket.pack.fuel.aboard.why"
                        : need.kind().whyKey()).withStyle(ChatFormatting.GRAY));
                if (!aboard) {
                    lines.add(Component.translatable(need.met() ? "gui.nerospace.rocket.pack.have"
                            : "gui.nerospace.rocket.pack.missing").withStyle(ChatFormatting.GRAY));
                }
                ink.tooltip(lines);
            }
        }
    }

    /** A requirement row's bare text (the glyph and colour carry met / not met). */
    public static Component needText(GearRequirements.Need need) {
        return need.kind() == GearRequirements.Kind.TIER
                ? Component.translatable("gui.nerospace.rocket.gear.tier", need.tier())
                : Component.translatable(GearRequirements.langKey(need.kind()));
    }

    public static int mix(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF;
        int ag = (a >> 8) & 0xFF;
        int ab = a & 0xFF;
        int r = Math.round(ar + (((b >> 16) & 0xFF) - ar) * t);
        int gg = Math.round(ag + (((b >> 8) & 0xFF) - ag) * t);
        int bl = Math.round(ab + ((b & 0xFF) - ab) * t);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }

    /**
     * Text drawing at panel-relative positions with the console's three rules, collecting at most one hover tooltip
     * per frame. Widths are visible widths (the font's advance minus its trailing pixel).
     *
     * <ul>
     *   <li>{@link #fit}: cut with an ellipsis; when cut, the full text is the tooltip over the label.</li>
     *   <li>{@link #wrap2}: at most two lines on a 9 px pitch; a third line cuts the second (full text as tooltip).</li>
     *   <li>{@link #drop}: not drawn at all when it does not fit (an icon beside it says the same).</li>
     * </ul>
     */
    public static final class Ink {

        public final GuiGraphicsExtractor g;
        public final Font font;
        public final int left;
        public final int top;
        private final int mouseX;
        private final int mouseY;
        @Nullable
        private List<Component> tooltip;

        public Ink(GuiGraphicsExtractor g, Font font, int left, int top, int mouseX, int mouseY) {
            this.g = g;
            this.font = font;
            this.left = left;
            this.top = top;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
        }

        /** Visible width of {@code text}. */
        public int width(Component text) {
            return Math.max(0, this.font.width(text) - 1);
        }

        /** {@code text} if its visible width fits {@code w}, else cut with an ellipsis. */
        public Component cut(Component text, int w) {
            return SpaceButton.fit(this.font, text, w + 1);
        }

        /** Whether the mouse is over the panel-relative rect. */
        public boolean hovered(int dx, int dy, int w, int h) {
            int mx = this.mouseX - this.left;
            int my = this.mouseY - this.top;
            return mx >= dx && my >= dy && mx < dx + w && my < dy + h;
        }

        /** Sets this frame's tooltip unless one is already set. */
        public void tooltip(List<Component> lines) {
            if (this.tooltip == null && !lines.isEmpty()) {
                this.tooltip = lines;
            }
        }

        @Nullable
        public List<Component> tooltip() {
            return this.tooltip;
        }

        public void text(Component text, int dx, int dy, int colour, boolean shadow) {
            this.g.text(this.font, text, this.left + dx, this.top + dy, colour, shadow);
        }

        /** FIT(w) at {@code (dx, dy)}; returns the drawn visible width. */
        public int fit(Component text, int dx, int dy, int w, int colour, boolean shadow) {
            Component shown = cut(text, w);
            text(shown, dx, dy, colour, shadow);
            if (shown != text && hovered(dx, dy, w, 9)) {
                tooltip(List.of(text));
            }
            return width(shown);
        }

        /** FIT(w), right-aligned so the last pixel is at {@code right - 1}; returns the drawn text's left x. */
        public int fitRight(Component text, int right, int dy, int w, int colour) {
            Component shown = cut(text, w);
            int x = right - width(shown);
            text(shown, x, dy, colour, false);
            if (shown != text && hovered(right - w, dy, w, 9)) {
                tooltip(List.of(text));
            }
            return x;
        }

        /** DROP(w): draws {@code text} only if it fits; returns whether it was drawn. */
        public boolean drop(Component text, int dx, int dy, int w, int colour) {
            if (width(text) > w) {
                return false;
            }
            text(text, dx, dy, colour, false);
            return true;
        }

        /** The one or two lines WRAP2(w) draws for {@code text}. */
        public List<String> wrapLines(Component text, int w) {
            List<String> all = lines(text.getString(), w);
            if (all.size() <= 2) {
                return all;
            }
            StringBuilder rest = new StringBuilder(all.get(1));
            for (int i = 2; i < all.size(); i++) {
                rest.append(' ').append(all.get(i));
            }
            return List.of(all.get(0), cut(Component.literal(rest.toString()), w).getString());
        }

        /** WRAP2(w) with the first line at {@code dy}; returns the number of lines drawn. */
        public int wrap2(Component text, int dx, int dy, int w, int colour) {
            List<String> shown = wrapLines(text, w);
            drawLines(shown, dx, dy, colour);
            if (lines(text.getString(), w).size() > 2 && hovered(dx, dy, w, 18)) {
                tooltip(List.of(text));
            }
            return shown.size();
        }

        /** Draws already wrapped lines on a 9 px pitch. */
        public void drawLines(List<String> shown, int dx, int dy, int colour) {
            for (int i = 0; i < shown.size(); i++) {
                text(Component.literal(shown.get(i)), dx, dy + 9 * i, colour, false);
            }
        }

        /** Greedy word wrap of {@code s} at visible width {@code w}; a word longer than a line is broken. */
        private List<String> lines(String s, int w) {
            List<String> out = new ArrayList<>();
            String current = "";
            for (String word : s.split(" ")) {
                if (word.isEmpty()) {
                    continue;
                }
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (visible(candidate) <= w) {
                    current = candidate;
                    continue;
                }
                if (!current.isEmpty()) {
                    out.add(current);
                }
                current = word;
                while (visible(current) > w) {
                    String part = this.font.plainSubstrByWidth(current, w + 1);
                    if (part.isEmpty()) {
                        part = current.substring(0, 1);
                    }
                    out.add(part);
                    current = current.substring(part.length());
                }
            }
            if (!current.isEmpty()) {
                out.add(current);
            }
            return out;
        }

        private int visible(String s) {
            return Math.max(0, this.font.width(s) - 1);
        }
    }
}
