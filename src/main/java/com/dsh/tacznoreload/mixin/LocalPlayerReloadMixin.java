package com.dsh.tacznoreload.mixin;

import com.dsh.tacznoreload.TaCZNoReloadMod;
import com.tacz.guns.client.gameplay.LocalPlayerReload;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stops the client-side prediction / sound / animation when the reload key is pressed. */
@Mixin(value = LocalPlayerReload.class, remap = false)
public abstract class LocalPlayerReloadMixin {
    @Shadow
    @Final
    private LocalPlayer player;

    @Inject(method = "reload", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$cancelReload(CallbackInfo ci) {
        if (TaCZNoReloadMod.isActive(this.player)) {
            ci.cancel();
        }
    }
}
