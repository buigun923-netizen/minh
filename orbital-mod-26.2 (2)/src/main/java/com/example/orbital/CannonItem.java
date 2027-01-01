package com.example.orbital;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class CannonItem extends Item {
    public enum Type { BOSS, STRIKE, BLUE_SKULL, SKULL }

    private static final double RANGE = 200;
    private final Type type;

    public CannonItem(Properties properties, Type type) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        HitResult hit = player.pick(RANGE, 1.0F, false);
        if (hit.getType() == HitResult.Type.MISS) return InteractionResult.FAIL;

        if (level instanceof ServerLevel server) {
            Vec3 target = hit.getLocation();
            switch (type) {
                case BOSS -> boss(server, target);
                case STRIKE -> strike(server, target);
                case BLUE_SKULL -> skulls(server, target, true);
                case SKULL -> skulls(server, target, false);
            }
            ItemStack stack = player.getItemInHand(hand);
            stack.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    // Drops a Wither and a Warden on the target
    private void boss(ServerLevel level, Vec3 t) {
        spawn(level, "wither", t.add(-3, 30, 0), Vec3.ZERO);
        spawn(level, "warden", t.add(3, 30, 0), Vec3.ZERO);
    }

    // Rings of TNT falling from the sky
    private void strike(ServerLevel level, Vec3 t) {
        tnt(level, t.add(0, 40, 0));
        for (int ring = 1; ring <= 4; ring++) {
            int count = ring * 8;
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count;
                tnt(level, t.add(Math.cos(a) * ring * 3, 40, Math.sin(a) * ring * 3));
            }
        }
    }

    private void tnt(ServerLevel level, Vec3 pos) {
        Entity e = spawn(level, "tnt", pos, Vec3.ZERO);
        if (e instanceof PrimedTnt primed) primed.setFuse(70);
    }

    // 7x7 barrage of wither skulls, blue or black
    private void skulls(ServerLevel level, Vec3 t, boolean blue) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                Entity e = spawn(level, "wither_skull", t.add(x * 2, 30, z * 2), new Vec3(0, -1, 0));
                if (e instanceof WitherSkull skull) skull.setDangerous(blue);
            }
        }
    }

    private Entity spawn(ServerLevel level, String id, Vec3 pos, Vec3 motion) {
        Entity e = BuiltInRegistries.ENTITY_TYPE
                .getValue(Identifier.withDefaultNamespace(id))
                .create(level, EntitySpawnReason.TRIGGERED);
        if (e == null) return null;
        e.snapTo(pos.x, pos.y, pos.z, 0, 0);
        e.setDeltaMovement(motion);
        level.addFreshEntity(e);
        return e;
    }
}
