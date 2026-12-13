package com.example.meteorlike;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Singleplayer-only spear tweaks. Gated by MaceFeatures.allowed(). */
public final class SpearFeatures {
    private static final Identifier REACH_ID = Identifier.fromNamespaceAndPath("meteorlike", "spear_reach");
    private static boolean prevDown;
    private static int lungeCooldown;

    private SpearFeatures() {}

    public static boolean isSpear(ItemStack s) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().endsWith("_spear");
    }

    public static void register() {
        // One tap: extra damage dealt on the integrated server right before vanilla applies the spear hit.
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!MaceFeatures.allowed() || level.isClientSide()) return InteractionResult.PASS;
            if (ModuleManager.spearOneTap.enabled && isSpear(player.getMainHandItem())
                    && entity instanceof LivingEntity le && level instanceof ServerLevel sl) {
                le.hurtServer(sl, sl.damageSources().playerAttack(player), (float) ModuleManager.oneTapDamage.value);
            }
            return InteractionResult.PASS;
        });

        // While wall-hitting, don't start breaking the wall you're stabbing through.
        AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) -> {
            if (MaceFeatures.allowed() && ModuleManager.spearReach.enabled && ModuleManager.spearWalls.value
                    && isSpear(player.getMainHandItem())) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(SpearFeatures::tick);
    }

    private static void tick(Minecraft mc) {
        Player p = mc.player;
        if (p == null || mc.gameMode == null) { prevDown = false; return; }

        boolean holding = isSpear(p.getMainHandItem());
        boolean reachOn = MaceFeatures.allowed() && ModuleManager.spearReach.enabled && holding;
        double extra = ModuleManager.spearExtra.value;
        setReach(p, reachOn, extra);
        MinecraftServer server = mc.getSingleplayerServer();
        if (server != null) {
            UUID id = p.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(id);
                if (sp != null) setReach(sp, reachOn, extra);
            });
        }

        if (lungeCooldown > 0) lungeCooldown--;
        boolean down = mc.options.keyAttack.isDown() && mc.gui.screen() == null;
        boolean pressed = down && !prevDown;
        prevDown = down;
        if (!pressed || !holding || !MaceFeatures.allowed()) return;

        lunge(p);
        wallAttack(mc, p);
    }

    /** Emulates a stronger Lunge: speed = lungeLevel * multiplier * speedPerLevel (capped). */
    private static void lunge(Player p) {
        if (!ModuleManager.spearLunge.enabled || lungeCooldown > 0) return;
        int lvl = lungeLevel(p.getMainHandItem());
        if (lvl <= 0) return;
        double speed = Math.min(8.0, lvl * ModuleManager.lungeMult.value * ModuleManager.lungeBase.value);
        p.setDeltaMovement(p.getLookAngle().scale(speed));
        lungeCooldown = 10;
    }

    private static int lungeLevel(ItemStack stack) {
        ItemEnchantments ench = stack.getEnchantments();
        for (Holder<Enchantment> h : ench.keySet()) {
            if (h.getRegisteredName().endsWith("lunge")) return ench.getLevel(h);
        }
        return 0;
    }

    /** Attacks the first entity along your look ray, ignoring vanilla's block-limited targeting. */
    private static void wallAttack(Minecraft mc, Player p) {
        if (!ModuleManager.spearReach.enabled) return;
        if (mc.hitResult instanceof EntityHitResult) return;   // vanilla already attacks this one

        double range = Math.min(64.0, 3.0 + ModuleManager.spearExtra.value);
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        if (!ModuleManager.spearWalls.value) {
            BlockHitResult b = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (b.getType() != HitResult.Type.MISS) end = b.getLocation();
        }
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult r = ProjectileUtil.getEntityHitResult(p, eye, end, box,
                e -> !e.isSpectator() && e.isPickable(), range * range);
        if (r != null) {
            mc.gameMode.attack(p, r.getEntity());
            p.swing(InteractionHand.MAIN_HAND);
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
}
