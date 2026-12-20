package com.dsh.tacznoreload.mixin;

import com.dsh.tacznoreload.TaCZNoReloadMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops every ammo-consuming path that TaCZ's gun scripts (Lua) can reach while
 * shooting. Reload scripts are already blocked by the reload mixins.
 */
@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ModernKineticGunScriptAPIMixin {
    @Shadow
    private AbstractGunItem abstractGunItem;

    @Shadow
    private ItemStack itemStack;

    @Shadow
    private LivingEntity shooter;

    /**
     * Replaces the vanilla ammo-consumption step that runs once per fired bullet.
     * The bolt-specific state machine is kept intact:
     * - manual-action guns still clear the chamber (so racking the bolt still works);
     * - closed-bolt / open-bolt guns never spend a round and are always allowed to fire.
     */
    @Inject(method = "reduceAmmoOnce", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$reduceAmmoOnce(CallbackInfoReturnable<Boolean> cir) {
        if (!TaCZNoReloadMod.isActive(this.shooter)) {
            return;
        }
        Bolt bolt = TimelessAPI.getCommonGunIndex(this.abstractGunItem.getGunId(this.itemStack))
                .map(index -> index.getGunData().getBolt())
                .orElse(null);
        if (bolt == null) {
            cir.setReturnValue(false);
            return;
        }
        if (bolt == Bolt.MANUAL_ACTION) {
            if (!this.abstractGunItem.hasBulletInBarrel(this.itemStack)) {
                cir.setReturnValue(false);
            } else {
                this.abstractGunItem.setBulletInBarrel(this.itemStack, false);
                cir.setReturnValue(true);
            }
            return;
        }
        cir.setReturnValue(true);
    }

    /** Lua shoot scripts (e.g. Create Armorer) must not pull rounds out of the inventory. */
    @Inject(method = "consumeAmmoFromPlayer", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$consumeAmmoFromPlayer(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        if (!TaCZNoReloadMod.isActive(this.shooter)) {
            return;
        }
        cir.setReturnValue(Math.max(neededAmount, 0));
    }

    /**
     * Scripts such as spas_12's burst branch and the manual-action bolt ticks call
     * this directly. Report the amount as loaded but leave the magazine untouched.
     */
    @Inject(method = "removeAmmoFromMagazine", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$removeAmmoFromMagazine(int amount, CallbackInfoReturnable<Integer> cir) {
        if (!TaCZNoReloadMod.isActive(this.shooter)) {
            return;
        }
        cir.setReturnValue(Math.max(amount, 0));
    }
}
