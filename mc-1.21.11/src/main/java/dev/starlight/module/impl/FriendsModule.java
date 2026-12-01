package dev.starlight.module.impl;

import dev.starlight.friends.FriendManager;
import dev.starlight.module.*;
import dev.starlight.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;

/** Visuals → Friends: друзья помечаются зелёными искрами над головой. ПКМ по модулю в меню открывает список друзей. */
public class FriendsModule extends Module {
    public FriendsModule() { super("Friends", Category.VISUALS); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || mc.world.getTime() % 3 != 0) return;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !FriendManager.isFriend(p.getName().getString())) continue;
            double y = p.getY() + p.getHeight() + 0.5;
            for (int i = 0; i < 2; i++) {
                double a = Math.random() * Math.PI * 2;
                mc.world.addParticleClient(ParticleTypes.HAPPY_VILLAGER,
                    p.getX() + Math.cos(a) * 0.3, y + Math.random() * 0.3, p.getZ() + Math.sin(a) * 0.3, 0, 0, 0);
            }
        }
    }
}
