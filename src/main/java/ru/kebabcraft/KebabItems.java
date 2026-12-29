package ru.kebabcraft;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class KebabItems {
    private KebabItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KebabCraft.MOD_ID);

    public static final DeferredItem<Item> KEBAB_COIN = ITEMS.registerSimpleItem("kebab_coin");

    public static final DeferredItem<Item> CLASSIC_KEBAB = ITEMS.registerItem(
            "classic_kebab", Item::new,
            properties -> properties.food(new FoodProperties.Builder()
                    .nutrition(8).saturationModifier(0.75f).build())
    );

    public static final DeferredItem<Item> SPICY_KEBAB = ITEMS.registerItem(
            "spicy_kebab", Item::new,
            properties -> properties.food(new FoodProperties.Builder()
                    .nutrition(9).saturationModifier(0.8f).build())
    );

    public static final DeferredItem<Item> ROYAL_KEBAB = ITEMS.registerItem(
            "royal_kebab", Item::new,
            properties -> properties.food(new FoodProperties.Builder()
                    .nutrition(12).saturationModifier(1.0f).alwaysEdible().build())
    );

    public static final DeferredItem<Item> FALAFEL_WRAP = ITEMS.registerItem(
            "falafel_wrap", Item::new,
            properties -> properties.food(new FoodProperties.Builder()
                    .nutrition(7).saturationModifier(0.7f).build())
    );

    public static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(CLASSIC_KEBAB);
            event.accept(SPICY_KEBAB);
            event.accept(ROYAL_KEBAB);
            event.accept(FALAFEL_WRAP);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(KEBAB_COIN);
        }
    }
}
