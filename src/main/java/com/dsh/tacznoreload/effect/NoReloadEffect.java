package com.dsh.tacznoreload.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Marker effect: present on a living entity while TaCZ No Reload is active.
 * The effect itself has no tick behaviour; the mixins and tick handler do the work.
 */
public class NoReloadEffect extends MobEffect {
    public NoReloadEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8B923);
    }
}
