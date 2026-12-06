package za.co.neroland.nerospace.world.planet.solar;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import za.co.neroland.nerospace.rocket.GearRequirements;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitProtection;
import za.co.neroland.nerospace.suit.SuitView;
import za.co.neroland.nerospace.world.planet.HazardOrderRules;
import za.co.neroland.nerospace.world.planet.PlanetDefinition;
import za.co.neroland.nerospace.world.planet.Planets;

/**
 * Acid (Venus) and crush (the solid gas-giant crusts). Both are linings on top of the heat, cold and radiation
 * the suit already understands. An Adaptive Weave covers them. Creative and spectators are left alone.
 */
public final class ExtraHazards {

    private static final EquipmentSlot[] ARMOUR = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET };
    private static final int INTERVAL = 40;

    private ExtraHazards() {
    }

    public static void apply(ServerLevel level, ServerPlayer player) {
        if (player == null || player.getAbilities().instabuild || player.isSpectator()) {
            return;
        }
        if (player.tickCount % INTERVAL != 0) {
            return;
        }
        PlanetDefinition planet = Planets.get(level.dimension());
        if (planet == null) {
            return;
        }
        SuitProtection.Reading worn = SuitView.worn(player);
        boolean adaptive = worn.suit() == HazardOrderRules.SuitClass.ADAPTIVE;
        if (GearRequirements.acidWorld(planet.langId()) && !adaptive && !lined(player, SuitIds.ACID_LINING)) {
            player.hurtServer(level, level.damageSources().magic(), 1.0F);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.nerospace.venus.acid"));
        }
        if (GearRequirements.pressureWorld(planet.langId()) && !adaptive && !lined(player, SuitIds.PRESSURE_LINING)) {
            player.hurtServer(level, level.damageSources().generic(), 2.0F);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.nerospace.crust.pressure"));
        }
    }

    /** True when every unbreached suit piece carries {@code id}. */
    public static boolean lined(Player player, String id) {
        if (player == null) {
            return false;
        }
        for (EquipmentSlot slot : ARMOUR) {
            SuitProtection.Slot worn = SuitView.slot(player.getItemBySlot(slot));
            if (!worn.suit() || worn.breached() || worn.loadout() == null || !worn.loadout().linings().contains(id)) {
                return false;
            }
        }
        return true;
    }
}
