package com.dsh.tacznoreload;

import com.dsh.tacznoreload.effect.NoReloadEffect;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;

/**
 * TaCZ No Reload.
 *
 * <p>The feature is controlled by a vanilla-style boolean game rule,
 * {@code taczNoReload}, and is therefore toggled with the vanilla command:</p>
 * <pre>
 *   /gamerule taczNoReload true
 *   /gamerule taczNoReload false
 * </pre>
 *
 * <p>The value is saved with the world. Vanilla does not synchronise the value
 * of modded game rules to clients, so while the rule is true the server keeps
 * an infinite, hidden {@code tacznoreload:no_reload} status effect on every
 * player; the client mixin reads that synchronised effect. On the server the
 * game rule itself is authoritative (and also covers non-player shooters).</p>
 *
 * <p>The mixins in {@code com.dsh.tacznoreload.mixin} only act while
 * {@link #isActive(LivingEntity)} is true.</p>
 */
@Mod(TaCZNoReloadMod.MOD_ID)
public final class TaCZNoReloadMod {
    public static final String MOD_ID = "tacznoreload";

    /** Name shown to players in {@code /gamerule ...}. */
    public static final String RULE_NAME = "taczNoReload";

    /** Set in the mod constructor; read by the mixins. */
    public static GameRules.Key<GameRules.BooleanValue> RULE_NO_RELOAD;

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(net.minecraft.core.registries.Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredHolder<MobEffect, NoReloadEffect> NO_RELOAD =
            EFFECTS.register("no_reload", NoReloadEffect::new);

    public TaCZNoReloadMod(IEventBus modEventBus) {
        RULE_NO_RELOAD = registerBooleanGameRule(RULE_NAME, false);
        EFFECTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(TaCZNoReloadMod::onPlayerTick);
    }

    /**
     * Vanilla keeps {@code GameRules.register} and {@code BooleanValue.create}
     * package-private; call them reflectively so the rule behaves exactly like
     * a built-in boolean game rule (NBT persistence, /gamerule, suggestions).
     */
    @SuppressWarnings("unchecked")
    private static GameRules.Key<GameRules.BooleanValue> registerBooleanGameRule(String name, boolean defaultValue) {
        try {
            Method create = GameRules.BooleanValue.class.getDeclaredMethod("create", boolean.class);
            create.setAccessible(true);
            GameRules.Type<GameRules.BooleanValue> type =
                    (GameRules.Type<GameRules.BooleanValue>) create.invoke(null, defaultValue);
            Method register = GameRules.class.getDeclaredMethod(
                    "register", String.class, GameRules.Category.class, GameRules.Type.class);
            register.setAccessible(true);
            return (GameRules.Key<GameRules.BooleanValue>) register.invoke(null, name, GameRules.Category.PLAYER, type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to register game rule " + name, e);
        }
    }

    private static boolean ruleEnabled(LivingEntity entity) {
        GameRules rules = entity.level().getGameRules();
        return RULE_NO_RELOAD != null && rules.getBoolean(RULE_NO_RELOAD);
    }

    /**
     * True while no-reload is active for this entity. On the server the game
     * rule is authoritative; on the client only the synchronised status effect
     * is checked (the client's game rule copy is not updated by vanilla).
     */
    public static boolean isActive(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (entity.hasEffect(NO_RELOAD)) {
            return true;
        }
        return !entity.level().isClientSide() && ruleEnabled(entity);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        boolean enabled = ruleEnabled(player);
        // Mirror the server-side rule onto the player so the client receives it.
        if (enabled) {
            if (!player.hasEffect(NO_RELOAD)) {
                // Duration -1 = infinite. Visible/showIcon false keeps the HUD clean.
                player.addEffect(new MobEffectInstance(NO_RELOAD, -1, 0, false, false, false));
            }
        } else if (player.hasEffect(NO_RELOAD)) {
            player.removeEffect(NO_RELOAD);
            return;
        }
        if (!enabled) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IGun gun)) {
            return;
        }
        ResourceLocation gunId = gun.getGunId(stack);
        TimelessAPI.getCommonGunIndex(gunId).ifPresent(index -> topUp(gun, stack, index.getGunData()));
    }

    private static void topUp(IGun gun, ItemStack stack, GunData data) {
        // Inventory-fed guns (the minigun) have no magazine counter. Their ammo
        // check and consumption are both handled by the mixins instead.
        if (gun.useInventoryAmmo(stack)) {
            return;
        }
        int maxAmmo = AttachmentDataUtils.getAmmoCountWithAttachment(stack, data);
        if (maxAmmo > 0 && gun.getCurrentAmmoCount(stack) < maxAmmo) {
            gun.setCurrentAmmoCount(stack, maxAmmo);
        }
        // Closed-bolt guns keep a chambered round. Manual-action guns are left
        // alone so that their (unrelated) bolt/rack action still behaves normally.
        if (data.getBolt() == Bolt.CLOSED_BOLT && !gun.hasBulletInBarrel(stack)) {
            gun.setBulletInBarrel(stack, true);
        }
    }
}
