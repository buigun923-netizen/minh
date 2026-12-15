package com.example.meteorlike;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/** Meteor-style chat feedback: gray brackets, purple name, white text. */
public final class ChatMsg {
    private static final Style GRAY   = Style.EMPTY.withColor(TextColor.fromRgb(0xAAAAAA));
    private static final Style PURPLE = Style.EMPTY.withColor(TextColor.fromRgb(0x913DE2));
    private static final Style WHITE  = Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFFF));
    private static final Style GREEN  = Style.EMPTY.withColor(TextColor.fromRgb(0x55FF55));
    private static final Style RED    = Style.EMPTY.withColor(TextColor.fromRgb(0xFF5555));

    private ChatMsg() {}

    private static MutableComponent prefix() {
        return Component.empty()
                .append(Component.literal("[").withStyle(GRAY))
                .append(Component.literal("MeteorLike").withStyle(PURPLE))
                .append(Component.literal("] ").withStyle(GRAY));
    }

    private static void send(MutableComponent msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(msg, false);
    }

    public static void info(String text) {
        send(prefix().append(Component.literal(text).withStyle(WHITE)));
    }

    public static void toggle(Module m) {
        send(prefix()
                .append(Component.literal(m.name).withStyle(PURPLE))
                .append(Component.literal(" toggled ").withStyle(WHITE))
                .append(Component.literal(m.enabled ? "ON" : "OFF").withStyle(m.enabled ? GREEN : RED)));
    }
}
