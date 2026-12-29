package ru.kebabcraft.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "kebabcraft", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class KebabClientTick {
    private KebabClientTick() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (KebabKeyRegistration.OPEN_MENU.consumeClick()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.setScreen(new KebabScreen());
            }
        }
    }
}
