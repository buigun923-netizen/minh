package com.example.meteorlike;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Meteor-style ClickGUI: draggable category windows, left-click toggles, right-click expands settings. */
public class ClickGuiScreen extends net.minecraft.client.gui.screens.Screen {

    public static final int ACCENT   = 0xFF913DE2; // Meteor purple
    static final int BG_WINDOW       = 0xB4101010;
    static final int BG_HEADER       = 0xF0181818;
    static final int BG_HOVER        = 0x28FFFFFF;
    static final int BG_SETTING      = 0x50000000;
    static final int TEXT            = 0xFFFFFFFF;
    static final int TEXT_DIM        = 0xFFAAAAAA;

    static final int W = 110, HEADER_H = 15, MODULE_H = 13, SETTING_H = 12;

    private static final List<Win> WINDOWS = new ArrayList<>(); // static => positions persist
    private Win dragging;
    private int dragOffX, dragOffY;
    private Module.Num activeSlider;
    private Win sliderWin;

    public ClickGuiScreen() {
        super(Component.literal("ClickGUI"));
        if (WINDOWS.isEmpty()) {
            int x = 10;
            for (Category c : Category.values()) { WINDOWS.add(new Win(c, x, 10)); x += W + 8; }
        }
    }

    // ---------- rendering ----------
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, this.width, this.height, 0x60000000);
        for (Win w : WINDOWS) w.render(g, mx, my);
    }

    private class Win {
        final Category cat; int x, y; boolean open = true;
        final Set<Module> expanded = new HashSet<>();
        Win(Category c, int x, int y) { cat = c; this.x = x; this.y = y; }

        void render(GuiGraphicsExtractor g, int mx, int my) {
            List<Module> mods = ModuleManager.in(cat);
            int total = HEADER_H;
            if (open) for (Module m : mods) { total += MODULE_H; if (expanded.contains(m)) total += m.settings.size() * SETTING_H; }

            g.fill(x, y, x + W, y + total, BG_WINDOW);
            g.fill(x, y, x + W, y + HEADER_H, BG_HEADER);
            g.fill(x, y + HEADER_H - 1, x + W, y + HEADER_H, ACCENT);
            g.text(font, cat.title, x + (W - font.width(cat.title)) / 2, y + 4, TEXT, false);
            if (!open) return;

            int yy = y + HEADER_H;
            for (Module m : mods) {
                boolean hov = in(mx, my, x, yy, W, MODULE_H);
                if (m.enabled) g.fill(x, yy, x + W, yy + MODULE_H, (ACCENT & 0x00FFFFFF) | 0x70000000);
                if (hov) g.fill(x, yy, x + W, yy + MODULE_H, BG_HOVER);
                g.text(font, m.name, x + 4, yy + 3, m.enabled ? TEXT : TEXT_DIM, false);
                if (!m.settings.isEmpty()) {
                    String ind = expanded.contains(m) ? "-" : "+";
                    g.text(font, ind, x + W - 4 - font.width(ind), yy + 3, TEXT_DIM, false);
                }
                yy += MODULE_H;
                if (expanded.contains(m)) {
                    for (Module.Setting s : m.settings) {
                        g.fill(x, yy, x + W, yy + SETTING_H, BG_SETTING);
                        g.fill(x, yy, x + 2, yy + SETTING_H, ACCENT);
                        if (s instanceof Module.Bool b) {
                            g.text(font, b.name, x + 6, yy + 2, TEXT_DIM, false);
                            String v = b.value ? "ON" : "OFF";
                            g.text(font, v, x + W - 4 - font.width(v), yy + 2, b.value ? ACCENT : TEXT_DIM, false);
                        } else if (s instanceof Module.Num n) {
                            int bw = (int) ((W - 2) * n.ratio());
                            g.fill(x + 2, yy, x + 2 + bw, yy + SETTING_H, (ACCENT & 0x00FFFFFF) | 0x60000000);
                            g.text(font, n.name, x + 6, yy + 2, TEXT, false);
                            String v = trim(n.value);
                            g.text(font, v, x + W - 4 - font.width(v), yy + 2, TEXT_DIM, false);
                        }
                        yy += SETTING_H;
                    }
                }
            }
        }
    }

    // ---------- input ----------
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        double mx = e.x(), my = e.y(); int btn = e.button();
        for (int i = WINDOWS.size() - 1; i >= 0; i--) {
            Win w = WINDOWS.get(i);
            if (in(mx, my, w.x, w.y, W, HEADER_H)) {
                WINDOWS.remove(i); WINDOWS.add(w); // bring to front
                if (btn == 0) { dragging = w; dragOffX = (int) mx - w.x; dragOffY = (int) my - w.y; }
                else if (btn == 1) w.open = !w.open;
                return true;
            }
            if (!w.open) continue;
            int yy = w.y + HEADER_H;
            for (Module m : ModuleManager.in(w.cat)) {
                if (in(mx, my, w.x, yy, W, MODULE_H)) {
                    WINDOWS.remove(w); WINDOWS.add(w);
                    if (btn == 0) m.toggle();
                    else if (btn == 1 && !m.settings.isEmpty()) {
                        if (!w.expanded.remove(m)) w.expanded.add(m);
                    }
                    return true;
                }
                yy += MODULE_H;
                if (w.expanded.contains(m)) {
                    for (Module.Setting s : m.settings) {
                        if (in(mx, my, w.x, yy, W, SETTING_H)) {
                            if (s instanceof Module.Bool b && btn == 0) b.value = !b.value;
                            else if (s instanceof Module.Num n && btn == 0) {
                                activeSlider = n; sliderWin = w; n.setFromRatio((mx - w.x - 2) / (W - 4));
                            }
                            return true;
                        }
                        yy += SETTING_H;
                    }
                }
            }
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging != null) { dragging.x = (int) e.x() - dragOffX; dragging.y = (int) e.y() - dragOffY; return true; }
        if (activeSlider != null) { activeSlider.setFromRatio((e.x() - sliderWin.x - 2) / (W - 4)); return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null; activeSlider = null; sliderWin = null;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (Win w : WINDOWS) w.y += (int) (sy * 10);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------- helpers ----------
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
    private static String trim(double v) { return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v); }
}
