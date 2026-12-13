package com.example.meteorlike;

public enum Category {
    COMBAT("Combat"),
    SPEAR("Spear"),
    HUD("HUD"),
    MISC("Misc");

    public final String title;
    Category(String title) { this.title = title; }
}
