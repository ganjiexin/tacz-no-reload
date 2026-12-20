package com.dsh.tacznoreload.mixin;

import com.dsh.tacznoreload.TaCZNoReloadMod;
import com.tacz.guns.entity.shooter.LivingEntityReload;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server no longer accepts or starts a reload for any TaCZ firearm. */
@Mixin(value = LivingEntityReload.class, remap = false)
public abstract class LivingEntityReloadMixin {
    @Shadow
    @Final
    private LivingEntity shooter;

    @Inject(method = "reload", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$cancelReload(CallbackInfo ci) {
        if (TaCZNoReloadMod.isActive(this.shooter)) {
            ci.cancel();
        }
    }
}
