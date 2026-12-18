package com.example.meteorlike;

import net.minecraft.client.Minecraft;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();
    public static Module moduleList;
    public static Module maceSmash, noCooldown, extraReach, maceSwap;
    public static Module.Num smashHeight, reachAmount;
    public static Module.Bool smashAirOnly, swapBack;
    public static Module spearLunge, spearReach, spearOneTap, oldCombat;
    public static Module.Bool oldClear, oldNoDelay, oldBlock;
    public static Module.Num oldBlockTaken;
    public static Module.Num lungeMult, lungeBase, spearExtra, oneTapDamage;
    public static Module.Bool spearWalls;

    public static void init() {
        Module watermark = add(new Module("Watermark", "Shows a client watermark.", Category.HUD));
        watermark.hudLine = () -> "MeteorLike 1.0";
        watermark.enabled = true;

        Module fps = add(new Module("FPS", "Shows your frame rate.", Category.HUD));
        fps.hudLine = () -> "FPS: " + Minecraft.getInstance().getFps();

        Module coords = add(new Module("Coordinates", "Shows your position.", Category.HUD));
        Module.Num decimals = coords.num("Decimals", 1, 0, 3, 1);
        coords.hudLine = () -> {
            var p = Minecraft.getInstance().player;
            if (p == null) return null;
            String f = "%." + (int) decimals.value + "f";
            return String.format(Locale.ROOT, "XYZ: " + f + ", " + f + ", " + f, p.getX(), p.getY(), p.getZ());
        };

        moduleList = add(new Module("ModuleList", "Lists active modules (top-right).", Category.HUD));
        moduleList.bool("Shadow", true);

        // ---- Combat (singleplayer only, see MaceFeatures.allowed()) ----
        maceSmash = add(new Module("MaceSmash", "Smash attack without a real fall (singleplayer).", Category.COMBAT));
        smashHeight = maceSmash.num("Fake fall (blocks)", 20, 2, 100, 1);
        smashAirOnly = maceSmash.bool("Only when airborne", true);

        noCooldown = add(new Module("NoCooldown", "Attack cooldown always full (singleplayer).", Category.COMBAT));

        extraReach = add(new Module("Reach", "Extra entity reach (singleplayer).", Category.COMBAT));
        reachAmount = extraReach.num("Extra blocks", 2, 0.5, 6, 0.5);

        maceSwap = add(new Module("MaceSwap", "Swap to a hotbar Mace on attack, then back.", Category.COMBAT));
        swapBack = maceSwap.bool("Swap back", true);

        oldCombat = add(new Module("OldCombat", "1.8-style PvP: no attack cooldown on any item (singleplayer).", Category.COMBAT));
        oldClear = oldCombat.bool("Clear item cooldowns", true);
        oldBlock = oldCombat.bool("Sword block (hold RMB)", true);
        oldBlockTaken = oldCombat.num("Damage taken blocking", 0.5, 0.0, 1.0, 0.05);
        oldNoDelay = oldCombat.bool("No hit delay", false);

        // ---- Spear (singleplayer only) ----
        spearLunge = add(new Module("SpearLunge", "Lunge level x multiplier dash (needs a Lunge spear).", Category.SPEAR));
        lungeMult = spearLunge.num("Multiplier", 10, 1, 30, 1);
        lungeBase = spearLunge.num("Speed per level", 0.3, 0.1, 1.0, 0.05);

        spearReach = add(new Module("SpearReach", "Huge spear reach + hit through walls.", Category.SPEAR));
        spearExtra = spearReach.num("Extra blocks", 60, 1, 61, 1);
        spearWalls = spearReach.bool("Through walls", true);

        spearOneTap = add(new Module("SpearOneTap", "Spear hits deal huge damage.", Category.SPEAR));
        oneTapDamage = spearOneTap.num("Damage", 200, 20, 1000, 20);

        // Example module with settings, copy this to add your own.
        Module example = add(new Module("Example", "Demo module with settings.", Category.MISC));
        example.bool("Option A", true);
        example.bool("Option B", false);
        example.num("Value", 5, 0, 10, 0.5);
    }

    private static Module add(Module m) { MODULES.add(m); return m; }

    public static List<Module> in(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == c) out.add(m);
        return out;
    }
}
