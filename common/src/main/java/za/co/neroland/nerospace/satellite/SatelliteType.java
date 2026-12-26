package za.co.neroland.nerospace.satellite;

import java.util.Locale;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import org.jetbrains.annotations.Nullable;

/** What a satellite does. Saved by {@link #id()}, never by position, so a new type can go anywhere in the list. */
public enum SatelliteType {
    /** Counts the ore in the loaded chunks under it. */
    SURVEY(0xFFF5B642),
    /** Carries energy from uplink dishes to receiver dishes of the same owner. */
    RELAY(0xFF5BD88A),
    /** Sees a meteor coming long before the ordinary warning. */
    WATCH(0xFFF06060);

    /** An unknown id is an error, so a tolerant list drops that one row and keeps the rest. */
    public static final Codec<SatelliteType> CODEC = Codec.STRING.comapFlatMap(name -> {
        SatelliteType type = byId(name);
        return type == null ? DataResult.error(() -> "Unknown satellite type") : DataResult.success(type);
    }, SatelliteType::id);

    private final int accent;

    SatelliteType(int accent) {
        this.accent = accent;
    }

    /** The type's colour on screens and notices (ARGB). */
    public int accent() {
        return this.accent;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The satellite item's name key. */
    public String nameKey() {
        return "item.nerospace." + id() + "_satellite";
    }

    @Nullable
    public static SatelliteType byId(String id) {
        for (SatelliteType type : values()) {
            if (type.id().equals(id)) {
                return type;
            }
        }
        return null;
    }

    /** The type at {@code ordinal}, or {@link #SURVEY} for a number off the wire that fits none. */
    public static SatelliteType byOrdinal(int ordinal) {
        SatelliteType[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : SURVEY;
    }
}
