package com.example.orbital;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

public class OrbitalMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Item boss = register("boss_cannon", p -> new CannonItem(p, CannonItem.Type.BOSS));
        Item strike = register("strike_cannon", p -> new CannonItem(p, CannonItem.Type.STRIKE));
        Item skull = register("blue_skull_cannon", p -> new CannonItem(p, CannonItem.Type.BLUE_SKULL));
        Item black = register("skull_cannon", p -> new CannonItem(p, CannonItem.Type.SKULL));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(tab -> {
            tab.accept(boss);
            tab.accept(strike);
            tab.accept(skull);
            tab.accept(black);
        });
    }

    private static Item register(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("orbital", name));
        Item item = factory.apply(new Item.Properties().setId(key).durability(1));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
