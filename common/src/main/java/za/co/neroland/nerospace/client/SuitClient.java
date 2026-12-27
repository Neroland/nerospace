package za.co.neroland.nerospace.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerospace.network.ModNetwork;
import za.co.neroland.nerospace.network.SuitInputPayload;
import za.co.neroland.nerospace.network.SuitPulsePayload;
import za.co.neroland.nerospace.suit.SuitIds;
import za.co.neroland.nerospace.suit.SuitLoadout;
import za.co.neroland.nerospace.suit.SuitPiece;
import za.co.neroland.nerospace.suit.SuitPieceItem;
import za.co.neroland.nerospace.suit.SuitStacks;

/**
 * Client tick for the Pathfinder Suit, called from each loader's end-of-client-tick hook: opens the Suit Panel on
 * its key, fires the Survey Scanner on its key, shows the scanner's marks and sends the held flight inputs while
 * a Jump-Jet or Flight Harness is worn. The client only reports keys; the server decides flight, scans and energy.
 */
public final class SuitClient {

    private static final SuitInputState INPUT = new SuitInputState();

    private SuitClient() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            ClientSuit.clear();
            INPUT.reset();
            while (SuitKeys.PANEL.consumeClick()) {
                // drain
            }
            while (SuitKeys.SCANNER.consumeClick()) {
                // drain
            }
            SuitScanHighlights.clear();
            return;
        }
        while (SuitKeys.PANEL.consumeClick()) {
            if (screen(mc) == null && SuitPanelScreen.wearsAnySuitPiece(player)) {
                //? if >=26.2 {
                mc.gui.setScreen(new SuitPanelScreen());
                //?} else {
                /*mc.setScreen(new SuitPanelScreen());
                *///?}
            }
        }
        // Survey Scanner key: one pulse per press, outside screens. The server checks the module, suit, cooldown and
        // power and says on the action bar why a pulse did not fire.
        boolean pulse = false;
        while (SuitKeys.SCANNER.consumeClick()) {
            pulse = true;
        }
        if (pulse && screen(mc) == null) {
            ModNetwork.sendToServer(SuitPulsePayload.INSTANCE);
        }
        SuitScanHighlights.tick(mc);
        SatelliteNoticeHud.tick();
        int send = INPUT.sample(flightFitted(player), mc.options.keyJump.isDown(), mc.options.keyShift.isDown(),
                mc.options.keySprint.isDown(), SuitKeys.BRAKE.isDown());
        if (send != SuitInputState.NO_SEND) {
            ModNetwork.sendToServer(new SuitInputPayload(send));
        }
        SuitPlumes.tick(mc);
    }

    private static Object screen(Minecraft mc) {
        //? if >=26.2 {
        return mc.gui.screen();
        //?} else {
        /*return mc.screen;
        *///?}
    }

    /** A suit chest with a Jump-Jet, Flight Harness or Manoeuvring Thruster is worn (the synced item component is enough to know). */
    static boolean flightFitted(net.minecraft.world.entity.player.Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof SuitPieceItem piece) || piece.piece() != SuitPiece.CHEST) {
            return false;
        }
        SuitLoadout loadout = SuitStacks.loadout(chest);
        return loadout.hasModule(SuitIds.JUMP_JET) || loadout.hasModule(SuitIds.FLIGHT_HARNESS)
                || loadout.hasModule(SuitIds.MANOEUVRING_THRUSTER);
    }
}
