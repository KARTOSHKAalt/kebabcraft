package ru.kebabcraft;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import java.util.List;

@EventBusSubscriber(modid = KebabCraft.MOD_ID)
public final class KebabCommands {
    private static final int UNLOCK_PRICE = 1500;
    private static final int CASE_PRICE = 120;
    private static final List<String> SHOP_ITEMS = List.of("classic", "spicy", "royal", "falafel");

    private KebabCommands() {}

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("kebab")
                .executes(ctx -> help(ctx.getSource()))
                .then(Commands.literal("help").executes(ctx -> help(ctx.getSource())))
                .then(Commands.literal("balance").executes(ctx -> balance(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("daily").executes(ctx -> daily(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("unlock").executes(ctx -> unlock(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("free").executes(ctx -> toggleFree(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("case").executes(ctx -> openCase(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("buy")
                        .then(Commands.argument("item", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(SHOP_ITEMS, builder))
                                .executes(ctx -> buy(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "item")))))
                .then(Commands.literal("bank")
                        .then(Commands.literal("deposit")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> bank(ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "amount"), true))))
                        .then(Commands.literal("withdraw")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> bank(ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "amount"), false)))))
                .then(Commands.literal("pay")
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> pay(ctx.getSource().getPlayerOrException(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                IntegerArgumentType.getInteger(ctx, "amount")))))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("§6§lKEBABCRAFT §8/ §fКоманды"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab balance §7— баланс монет и банка"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab daily §7— ежедневная награда"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab buy <classic|spicy|royal|falafel> §7— купить еду"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab case §7— открыть кейс за 120 монет"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab unlock §7— купить безлимит за 1500 монет"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab free §7— включить/выключить купленный безлимит"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab bank deposit|withdraw <число> §7— операции с банком"), false);
        source.sendSuccess(() -> Component.literal("§e/kebab pay <игрок> <число> §7— перевод монет"), false);
        return 1;
    }

    private static int balance(ServerPlayer player) {
        int coins = player.getData(KebabData.COINS);
        int bank = player.getData(KebabData.BANK);
        player.sendSystemMessage(Component.literal("§6Кошелёк: §e" + coins + " §6монет  §8|  §6Банк: §e" + bank));
        return 1;
    }

    private static int daily(ServerPlayer player) {
        long currentDay = player.serverLevel().getDayTime() / 24000L;
        long lastClaimed = player.getData(KebabData.LAST_DAILY);
        if (lastClaimed == currentDay) {
            player.sendSystemMessage(Component.literal("§cТы уже забирал ежедневную награду сегодня. Приходи после следующего игрового дня!"));
            return 0;
        }
        player.setData(KebabData.LAST_DAILY, currentDay);
        addCoins(player, 150);
        player.sendSystemMessage(Component.literal("§aЕжедневный бонус получен: §e+150 кебаб-монет!"));
        return 1;
    }

    private static int unlock(ServerPlayer player) {
        if (player.getData(KebabData.PREMIUM)) {
            player.sendSystemMessage(Component.literal("§aБезлимит уже разблокирован. Его можно включать и выключать командой §e/kebab free§a."));
            return 1;
        }
        int coins = player.getData(KebabData.COINS);
        if (coins < UNLOCK_PRICE) {
            player.sendSystemMessage(Component.literal("§cНе хватает монет. Нужно " + UNLOCK_PRICE + ", у тебя " + coins + ". Заработай монеты через §e/kebab daily§c."));
            return 0;
        }
        player.setData(KebabData.COINS, coins - UNLOCK_PRICE);
        player.setData(KebabData.PREMIUM, true);
        player.setData(KebabData.FREE_MODE, true);
        player.sendSystemMessage(Component.literal("§6§lПОЗДРАВЛЯЕМ! §aТы открыл KEBAБ-БЕЗЛИМИТ навсегда для этого мира. В настройках можно выключить бесплатные покупки."));
        return 1;
    }

    private static int toggleFree(ServerPlayer player) {
        if (!player.getData(KebabData.PREMIUM)) {
            player.sendSystemMessage(Component.literal("§cСначала разблокируй безлимит: §e/kebab unlock §7(1500 монет)."));
            return 0;
        }
        boolean enabled = !player.getData(KebabData.FREE_MODE);
        player.setData(KebabData.FREE_MODE, enabled);
        player.sendSystemMessage(Component.literal(enabled
                ? "§aБесплатный доступ включён. Покупки в магазине стоят 0 монет."
                : "§eБесплатный доступ выключен. Теперь покупки снова стоят монеты."));
        return 1;
    }

    private static int buy(ServerPlayer player, String id) {
        Item item;
        int price;
        String title;
        switch (id.toLowerCase()) {
            case "classic" -> { item = KebabItems.CLASSIC_KEBAB.get(); price = 30; title = "Классический кебаб"; }
            case "spicy" -> { item = KebabItems.SPICY_KEBAB.get(); price = 45; title = "Острый кебаб"; }
            case "royal" -> { item = KebabItems.ROYAL_KEBAB.get(); price = 80; title = "Королевский кебаб"; }
            case "falafel" -> { item = KebabItems.FALAFEL_WRAP.get(); price = 25; title = "Фалафель-ролл"; }
            default -> {
                player.sendSystemMessage(Component.literal("§cТакого товара нет. Доступно: classic, spicy, royal, falafel."));
                return 0;
            }
        }
        boolean free = player.getData(KebabData.PREMIUM) && player.getData(KebabData.FREE_MODE);
        int coins = player.getData(KebabData.COINS);
        if (!free && coins < price) {
            player.sendSystemMessage(Component.literal("§cНе хватает монет. Цена: " + price + ", баланс: " + coins + "."));
            return 0;
        }
        if (!free) player.setData(KebabData.COINS, coins - price);
        give(player, new ItemStack(item));
        player.sendSystemMessage(Component.literal("§aПокупка успешна: §f" + title + (free ? " §a— бесплатно!" : " §7за " + price + " монет.")));
        return 1;
    }

    private static int openCase(ServerPlayer player) {
        boolean free = player.getData(KebabData.PREMIUM) && player.getData(KebabData.FREE_MODE);
        int coins = player.getData(KebabData.COINS);
        if (!free && coins < CASE_PRICE) {
            player.sendSystemMessage(Component.literal("§cКейс стоит " + CASE_PRICE + " монет. Баланс: " + coins + "."));
            return 0;
        }
        if (!free) player.setData(KebabData.COINS, coins - CASE_PRICE);
        int roll = RandomSource.create().nextInt(100);
        ItemStack reward;
        String rewardName;
        if (roll < 55) {
            reward = new ItemStack(KebabItems.CLASSIC_KEBAB.get(), 2);
            rewardName = "2 классических кебаба";
        } else if (roll < 82) {
            reward = new ItemStack(KebabItems.SPICY_KEBAB.get(), 2);
            rewardName = "2 острых кебаба";
        } else if (roll < 97) {
            reward = new ItemStack(KebabItems.FALAFEL_WRAP.get(), 3);
            rewardName = "3 фалафель-ролла";
        } else {
            reward = new ItemStack(KebabItems.ROYAL_KEBAB.get(), 2);
            rewardName = "2 КОРОЛЕВСКИХ КЕБАБА — ДЖЕКПОТ!";
        }
        give(player, reward);
        player.sendSystemMessage(Component.literal("§6Кейс открыт! §fВыпало: §e" + rewardName + (free ? " §a(бесплатно)" : "")));
        return 1;
    }

    private static int bank(ServerPlayer player, int amount, boolean deposit) {
        int coins = player.getData(KebabData.COINS);
        int bank = player.getData(KebabData.BANK);
        if (deposit) {
            if (coins < amount) {
                player.sendSystemMessage(Component.literal("§cВ кошельке недостаточно монет."));
                return 0;
            }
            player.setData(KebabData.COINS, coins - amount);
            player.setData(KebabData.BANK, bank + amount);
            player.sendSystemMessage(Component.literal("§aВ банк внесено " + amount + " монет."));
        } else {
            if (bank < amount) {
                player.sendSystemMessage(Component.literal("§cВ банке недостаточно монет."));
                return 0;
            }
            player.setData(KebabData.BANK, bank - amount);
            player.setData(KebabData.COINS, coins + amount);
            player.sendSystemMessage(Component.literal("§aИз банка снято " + amount + " монет."));
        }
        return 1;
    }

    private static int pay(ServerPlayer sender, ServerPlayer target, int amount) {
        if (sender == target) {
            sender.sendSystemMessage(Component.literal("§cНельзя переводить монеты самому себе."));
            return 0;
        }
        int balance = sender.getData(KebabData.COINS);
        if (balance < amount) {
            sender.sendSystemMessage(Component.literal("§cНедостаточно монет для перевода."));
            return 0;
        }
        sender.setData(KebabData.COINS, balance - amount);
        target.setData(KebabData.COINS, target.getData(KebabData.COINS) + amount);
        sender.sendSystemMessage(Component.literal("§aТы отправил " + amount + " монет игроку " + target.getName().getString() + "."));
        target.sendSystemMessage(Component.literal("§aТебе пришло " + amount + " кебаб-монет от " + sender.getName().getString() + "."));
        return 1;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void addCoins(ServerPlayer player, int amount) {
        player.setData(KebabData.COINS, player.getData(KebabData.COINS) + amount);
    }

    @SubscribeEvent
    public static void rewardMobKills(LivingDeathEvent event) {
        Entity killer = event.getSource().getEntity();
        if (event.getEntity() instanceof Monster && killer instanceof ServerPlayer player) {
            int kills = player.getData(KebabData.MOB_KILLS) + 1;
            player.setData(KebabData.MOB_KILLS, kills);
            addCoins(player, 3);
            player.displayClientMessage(Component.literal("§6+3 кебаб-монеты за победу над монстром"), true);
            if (kills % 10 == 0) {
                addCoins(player, 75);
                player.sendSystemMessage(Component.literal("§d§lЗАДАНИЕ ВЫПОЛНЕНО! §f10 монстров побеждено: §e+75 монет."));
            }
        }
    }
}
