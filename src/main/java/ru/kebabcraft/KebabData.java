package ru.kebabcraft;

import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class KebabData {
    private KebabData() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, KebabCraft.MOD_ID);

    public static final Supplier<AttachmentType<Integer>> COINS = ATTACHMENTS.register(
            "coins", () -> AttachmentType.builder(() -> 250)
                    .serialize(Codec.INT.fieldOf("coins"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.VAR_INT)
                    .build()
    );

    public static final Supplier<AttachmentType<Integer>> BANK = ATTACHMENTS.register(
            "bank", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT.fieldOf("bank"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.VAR_INT)
                    .build()
    );

    public static final Supplier<AttachmentType<Boolean>> PREMIUM = ATTACHMENTS.register(
            "premium_access", () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("premium_access"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.BOOL)
                    .build()
    );

    public static final Supplier<AttachmentType<Boolean>> FREE_MODE = ATTACHMENTS.register(
            "free_mode", () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("free_mode"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.BOOL)
                    .build()
    );

    public static final Supplier<AttachmentType<Long>> LAST_DAILY = ATTACHMENTS.register(
            "last_daily", () -> AttachmentType.builder(() -> -1L)
                    .serialize(Codec.LONG.fieldOf("last_daily"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.VAR_LONG)
                    .build()
    );

    public static final Supplier<AttachmentType<Integer>> MOB_KILLS = ATTACHMENTS.register(
            "mob_kills", () -> AttachmentType.builder(() -> 0)
                    .serialize(Codec.INT.fieldOf("mob_kills"))
                    .copyOnDeath()
                    .sync(ByteBufCodecs.VAR_INT)
                    .build()
    );
}
