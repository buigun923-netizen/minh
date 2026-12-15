package com.example.meteorlike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Module {
    public final String name, description;
    public final Category category;
    public boolean enabled;
    public final List<Setting> settings = new ArrayList<>();
    /** If not null, this line is drawn in the top-left HUD while the module is enabled. */
    public Supplier<String> hudLine;

    public Module(String name, String description, Category category) {
        this.name = name; this.description = description; this.category = category;
    }

    public void toggle() { enabled = !enabled; ChatMsg.toggle(this); }

    public Bool bool(String n, boolean def) { Bool b = new Bool(n, def); settings.add(b); return b; }
    public Num num(String n, double def, double min, double max, double step) {
        Num s = new Num(n, def, min, max, step); settings.add(s); return s;
    }

    public abstract static class Setting {
        public final String name;
        protected Setting(String name) { this.name = name; }
    }

    public static class Bool extends Setting {
        public boolean value;
        public Bool(String n, boolean v) { super(n); value = v; }
    }

    public static class Num extends Setting {
        public double value; public final double min, max, step;
        public Num(String n, double v, double min, double max, double step) {
            super(n); this.value = v; this.min = min; this.max = max; this.step = step;
        }
        public void setFromRatio(double r) {
            r = Math.max(0, Math.min(1, r));
            double v = min + r * (max - min);
            value = Math.max(min, Math.min(max, Math.round(v / step) * step));
        }
        public double ratio() { return (value - min) / (max - min); }
    }
}
