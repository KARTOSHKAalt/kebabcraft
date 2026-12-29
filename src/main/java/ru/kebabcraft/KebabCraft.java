package ru.kebabcraft;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(KebabCraft.MOD_ID)
public final class KebabCraft {
    public static final String MOD_ID = "kebabcraft";

    public KebabCraft(IEventBus modEventBus) {
        KebabData.ATTACHMENTS.register(modEventBus);
        KebabItems.ITEMS.register(modEventBus);
        modEventBus.addListener(KebabItems::addToCreativeTab);
    }
}
