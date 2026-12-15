package com.example.meteorlike;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.util.UUID;

/**
 * 1.8-style combat for singleplayer: the attack-strength meter is kept full every tick,
 * so every item (swords, axes, mace, spear, hand...) swings at full damage with no cooldown.
 * Optionally also clears item-use cooldowns (ender pearl, shield, etc.).
 */
public final class OldCombat {
    private static volatile UUID me;
    private static Field cooldownField;

    private OldCombat() {}

    private static boolean active() {
        return ModuleManager.oldCombat.enabled && MaceFeatures.allowed();
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) { me = null; return; }
            me = mc.player.getUUID();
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
