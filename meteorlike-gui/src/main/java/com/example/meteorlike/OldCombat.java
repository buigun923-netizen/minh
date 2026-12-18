package com.example.meteorlike;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.UUID;

/**
 * 1.8-style combat for singleplayer:
 *  - attack strength is forced to FULL right before every hit, so spam clicking always does full damage
 *    (and crits are always possible), plus the meter stays full
 *  - optional: clear item-use cooldowns
 *  - sword blocking: hold right click with a sword to take reduced damage from attacks
 *  - optional: remove hit delay (i-frames) on the target
 */
public final class OldCombat {
    private static volatile UUID me;
    private static volatile boolean blocking;
    private static boolean reentrant;          // server thread only
    private static Field cooldownField;

    private OldCombat() {}

    private static boolean active() {
        return ModuleManager.oldCombat.enabled && MaceFeatures.allowed();
    }

    public static boolean isSword(ItemStack s) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_sword");
    }

    public static void register() {
        // Runs on both sides immediately before vanilla computes the hit.
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!active()) return InteractionResult.PASS;
            fill(player);
            if (!level.isClientSide() && ModuleManager.oldNoDelay.value) entity.invulnerableTime = 0;
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) { me = null; blocking = false; return; }
            me = mc.player.getUUID();
            blocking = active() && ModuleManager.oldBlock.value
                    && mc.options.keyUse.isDown() && mc.gui.screen() == null
                    && isSword(mc.player.getMainHandItem());
            if (!active()) return;
            fill(mc.player);
            if (ModuleManager.oldClear.value) clear(mc.player);
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            UUID id = me;
            if (id == null || !active()) return;
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;
            fill(sp);
            if (ModuleManager.oldClear.value) clear(sp);
        });

        // Sword block: scale damage that comes from an entity (mobs, arrows...), not fall/fire/etc.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (reentrant || !blocking) return true;
            if (!(entity instanceof ServerPlayer sp) || !sp.getUUID().equals(me)) return true;
            if (!isSword(sp.getMainHandItem())) return true;
            if (source.getEntity() == null && source.getDirectEntity() == null) return true;
            if (!(sp.level() instanceof ServerLevel sl)) return true;
            reentrant = true;
            try {
                sp.hurtServer(sl, source, (float) (amount * ModuleManager.oldBlockTaken.value));
            } finally {
                reentrant = false;
            }
            return false;   // cancel the original, full-damage hit
        });
    }

    private static void clear(Player p) {
        ItemCooldowns cd = p.getCooldowns();
        for (int i = 0; i < 9; i++) clearStack(cd, p.getInventory().getItem(i));
        clearStack(cd, p.getOffhandItem());
    }

    private static void clearStack(ItemCooldowns cd, ItemStack s) {
        if (s.isEmpty()) return;
        Identifier group = cd.getCooldownGroup(s);
        if (group != null) cd.removeCooldown(group);
    }

    /** attackStrengthTicker is private; Minecraft 26.x is unobfuscated so the name is stable. */
    private static void fill(Player p) {
        try {
            if (cooldownField == null) {
                for (Class<?> c = p.getClass(); c != null && cooldownField == null; c = c.getSuperclass()) {
                    try { cooldownField = c.getDeclaredField("attackStrengthTicker"); } catch (NoSuchFieldException ignored) {}
                }
                if (cooldownField == null) return;
                cooldownField.setAccessible(true);
            }
            cooldownField.setInt(p, 1000);
        } catch (Exception ignored) {}
    }
}
