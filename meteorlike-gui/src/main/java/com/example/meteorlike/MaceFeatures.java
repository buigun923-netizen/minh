package com.example.meteorlike;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Singleplayer-only mace tweaks. Everything is gated by {@link #allowed()}:
 * it is false on any multiplayer server and on a singleplayer world opened to LAN.
 */
public final class MaceFeatures {
    private static final Identifier REACH_ID = Identifier.fromNamespaceAndPath("meteorlike", "extra_reach");

    private static int restoreSlot = -1;                                   // client thread
    private static final Map<UUID, double[]> pending = new HashMap<>();    // server thread: {original, fake}
    private static Field cooldownField;

    private MaceFeatures() {}

    /** True only in a private singleplayer world. */
    public static boolean allowed() {
        MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
        return s != null && !s.isPublished();
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!allowed()) return InteractionResult.PASS;
            if (level.isClientSide()) onClientAttack(player);
            else onServerAttack((ServerPlayer) player);
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(MaceFeatures::clientTick);
        ServerTickEvents.END_SERVER_TICK.register(MaceFeatures::serverTick);
    }

    // ---------------- client side ----------------
    private static void onClientAttack(Player p) {
        // Hotbar swap: runs before vanilla sends the attack, which syncs the new slot first.
        if (ModuleManager.maceSwap.enabled && !p.getMainHandItem().is(Items.MACE)) {
            Inventory inv = p.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i).is(Items.MACE)) {
                    restoreSlot = inv.getSelectedSlot();
                    inv.setSelectedSlot(i);
                    break;
                }
            }
        }
        if (ModuleManager.noCooldown.enabled) fillCooldown(p);
    }

    private static void clientTick(Minecraft mc) {
        if (mc.player == null) return;
        if (restoreSlot >= 0) {
            if (ModuleManager.swapBack.value) mc.player.getInventory().setSelectedSlot(restoreSlot);
            restoreSlot = -1;
        }
        applyReach(mc);
    }

    private static void applyReach(Minecraft mc) {
        boolean on = allowed() && ModuleManager.extraReach.enabled;
        double amount = ModuleManager.reachAmount.value;
        setReach(mc.player, on, amount);
        MinecraftServer server = mc.getSingleplayerServer();
        if (server != null) {
            UUID id = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) setReach(sp, on, amount);
            });
        }
    }

    private static void setReach(Player p, boolean on, double amount) {
        AttributeInstance inst = p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (inst == null) return;
        AttributeModifier cur = inst.getModifier(REACH_ID);
        if (on) {
            if (cur == null || cur.amount() != amount)
                inst.addOrReplacePermanentModifier(new AttributeModifier(REACH_ID, amount, AttributeModifier.Operation.ADD_VALUE));
        } else if (cur != null) {
            inst.removeModifier(REACH_ID);
        }
    }

    // ---------------- server (integrated) side ----------------
    private static void onServerAttack(ServerPlayer p) {
        if (ModuleManager.noCooldown.enabled) fillCooldown(p);
        if (!p.getMainHandItem().is(Items.MACE)) return;

        if (ModuleManager.maceSmash.enabled) {
            if (ModuleManager.smashAirOnly.value && p.onGround()) return;
            double fake = ModuleManager.smashHeight.value;
            if (p.fallDistance < fake) {
                pending.put(p.getUUID(), new double[]{p.fallDistance, fake});
                p.fallDistance = fake;   // vanilla smash logic reads this when the hit lands
            }
        }
    }

    /** If the fake fall distance was not consumed by a smash, take it back so you don't eat fall damage. */
    private static void serverTick(MinecraftServer server) {
        if (pending.isEmpty()) return;
        for (Map.Entry<UUID, double[]> e : pending.entrySet()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(e.getKey());
            if (sp == null) continue;
            double orig = e.getValue()[0], fake = e.getValue()[1];
            if (sp.fallDistance >= fake) sp.fallDistance -= (fake - orig);
        }
        pending.clear();
    }

    // ---------------- helpers ----------------
    /** attackStrengthTicker is private; Minecraft 26.x is unobfuscated so the name is stable. */
    private static void fillCooldown(Player p) {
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
