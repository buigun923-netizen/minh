package com.example.meteorlike;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class MeteorLikeClient implements ClientModInitializer {
    public static KeyMapping openGui;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        MaceFeatures.register();
        SpearFeatures.register();
        OldCombat.register();

        openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.meteorlike.open_gui", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openGui.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new ClickGuiScreen());
            }
        });

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("meteorlike", "hud"),
                (graphics, tickCounter) -> HudRenderer.render(graphics));
    }
}
