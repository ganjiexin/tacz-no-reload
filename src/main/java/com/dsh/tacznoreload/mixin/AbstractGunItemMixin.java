package com.dsh.tacznoreload.mixin;

import com.dsh.tacznoreload.TaCZNoReloadMod;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Inventory-fed guns (the minigun) check the player's inventory before every shot.
 * Make that check always pass for them: the matching consumption path is already
 * disabled, so the gun fires without needing (or spending) any ammo items.
 */
@Mixin(value = AbstractGunItem.class, remap = false)
public abstract class AbstractGunItemMixin {
    @Inject(method = "hasInventoryAmmo", at = @At("HEAD"), cancellable = true, remap = false)
    private void tacznoreload$hasInventoryAmmo(LivingEntity shooter, ItemStack gun, boolean needCheckAmmo,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (TaCZNoReloadMod.isActive(shooter) && ((AbstractGunItem) (Object) this).useInventoryAmmo(gun)) {
            cir.setReturnValue(true);
        }
    }
}
