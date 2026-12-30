package net.anas.slotupgrades.mixin;

import net.anas.slotupgrades.Rows;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    /** The inventory opens at the top, and what is picked up fills it from there. */
    @Inject(method = "doCloseContainer", at = @At("TAIL"))
    private void backToTop(CallbackInfo info) {
        Rows.show((ServerPlayer) (Object) this, Rows.TOP);
    }
}
