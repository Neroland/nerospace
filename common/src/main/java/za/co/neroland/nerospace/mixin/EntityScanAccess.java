package za.co.neroland.nerospace.mixin;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Reaches {@link Entity}'s protected shared-flag setter. On a client, {@code setGlowingTag} only re-copies the
 * server-synced flag, so a client-only entity (the Survey Scanner's ore highlight, {@code client.SuitScanHighlights})
 * sets the glowing flag (index 6) itself. Same name from 1.20 to 26.3. No behaviour is changed.
 */
@Mixin(Entity.class)
public interface EntityScanAccess {

    @Invoker("setSharedFlag")
    void nerospace$setSharedFlag(int flag, boolean value);
}
