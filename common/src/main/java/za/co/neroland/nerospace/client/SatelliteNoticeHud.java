package za.co.neroland.nerospace.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.client.notify.HudNotification;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;
import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.network.SatelliteNoticePayload;
import za.co.neroland.nerospace.satellite.SatelliteContent;
import za.co.neroland.nerospace.satellite.SatelliteType;

/** Shows satellite notices in the notification stack every Neroland mod shares. */
final class SatelliteNoticeHud {

    private static final long METEOR_MS = 10_000L;
    private static final long PLAIN_MS = 6_000L;

    private SatelliteNoticeHud() {
    }

    static void tick() {
        SatelliteNoticePayload notice = ClientSatelliteNotices.take();
        if (notice == null) {
            return;
        }
        SatelliteType type = SatelliteType.byOrdinal(notice.satellite());
        String key = "notice.nerospace.satellite.";
        Component name = Component.translatable(type.nameKey());
        Component title;
        Component body;
        switch (notice.kind()) {
            case SatelliteNoticePayload.METEOR -> {
                title = Component.translatable(key + "meteor", notice.value());
                body = notice.distance() < 0 ? Component.translatable(key + "meteor.elsewhere")
                        : Component.translatable(key + "meteor.where", notice.distance(),
                                Component.translatable("direction.nerospace." + Math.floorMod(notice.direction(), 8)));
            }
            case SatelliteNoticePayload.LAUNCHED -> {
                title = Component.translatable(key + "launched");
                body = Component.translatable(key + "launched.body", name);
            }
            case SatelliteNoticePayload.REFUELLED -> {
                title = Component.translatable(key + "refuelled");
                body = Component.translatable(key + "refuelled.body", name);
            }
            default -> {
                title = Component.translatable(key + "expired");
                body = Component.translatable(key + "expired.body", name);
            }
        }
        NeroNotifications.post(HudNotification.builder(NerospaceCommon.MOD_ID).title(title).body(body)
                .icon(new ItemStack(SatelliteContent.itemOf(type))).accent(type.accent())
                .duration(notice.kind() == SatelliteNoticePayload.METEOR ? METEOR_MS : PLAIN_MS)
                .collapseKey(notice.kind() == SatelliteNoticePayload.METEOR ? "satellite_meteor" : null).build());
    }
}
