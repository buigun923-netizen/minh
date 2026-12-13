package com.example.meteorlike;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class HudRenderer {
    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        Font font = mc.font;

        int y = 4;
        for (Module m : ModuleManager.MODULES) {
            if (!m.enabled || m.hudLine == null) continue;
            String line = m.hudLine.get();
            if (line == null) continue;
            g.text(font, line, 4, y, m.name.equals("Watermark") ? ClickGuiScreen.ACCENT : 0xFFFFFFFF, true);
            y += 10;
        }

        if (ModuleManager.moduleList.enabled) {
            boolean shadow = ((Module.Bool) ModuleManager.moduleList.settings.get(0)).value;
            List<Module> active = new ArrayList<>();
            for (Module m : ModuleManager.MODULES) if (m.enabled) active.add(m);
            active.sort(Comparator.comparingInt((Module m) -> font.width(m.name)).reversed());
            int ry = 4, sw = mc.getWindow().getGuiScaledWidth();
            for (Module m : active) {
                g.text(font, m.name, sw - 4 - font.width(m.name), ry, ClickGuiScreen.ACCENT, shadow);
                ry += 10;
            }
        }
    }
}
