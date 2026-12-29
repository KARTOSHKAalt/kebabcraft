package ru.kebabcraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.kebabcraft.KebabData;

public final class KebabScreen extends Screen {
    private static final int PANEL_WIDTH = 760;
    private static final int PANEL_HEIGHT = 430;

    private static final String[] TAB_IDS = {
            "home", "shop", "cases", "bank", "quests", "market", "duels", "settings"
    };
    private static final String[] TAB_NAMES = {
            "Главная", "Магазин", "Кейсы", "Банк", "Задания", "Рынок", "Дуэли", "Настройки"
    };

    private String activeTab = "home";
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int contentX;
    private int contentW;

    public KebabScreen() {
        super(Component.literal("KebabCraft"));
    }

    @Override
    protected void init() {
        clearWidgets();
        panelW = Math.min(PANEL_WIDTH, this.width - 24);
        panelH = Math.min(PANEL_HEIGHT, this.height - 24);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        contentX = panelX + 178;
        contentW = panelW - 198;

        for (int i = 0; i < TAB_IDS.length; i++) {
            final String tabId = TAB_IDS[i];
            int y = panelY + 92 + i * 36;
            addRenderableWidget(Button.builder(Component.literal(TAB_NAMES[i]), button -> {
                activeTab = tabId;
                rebuildWidgets();
            }).bounds(panelX + 14, y, 150, 28).build());
        }
        addPageButtons();
    }

    private void addPageButtons() {
        int y = panelY + panelH - 66;
        int half = Math.max(100, (contentW - 12) / 2);
        switch (activeTab) {
            case "home" -> {
                actionButton("Забрать ежедневные +150", "kebab daily", contentX, y, contentW);
                actionButton("Показать баланс", "kebab balance", contentX, y - 38, contentW);
            }
            case "shop" -> {
                actionButton("Классический · 30", "kebab buy classic", contentX, y - 76, half);
                actionButton("Острый · 45", "kebab buy spicy", contentX + half + 12, y - 76, half);
                actionButton("Королевский · 80", "kebab buy royal", contentX, y - 38, half);
                actionButton("Фалафель · 25", "kebab buy falafel", contentX + half + 12, y - 38, half);
            }
            case "cases" -> actionButton("Открыть кейс · 120", "kebab case", contentX, y, contentW);
            case "bank" -> {
                actionButton("Внести 50", "kebab bank deposit 50", contentX, y, half);
                actionButton("Снять 50", "kebab bank withdraw 50", contentX + half + 12, y, half);
            }
            case "quests" -> {
                actionButton("Ежедневная награда", "kebab daily", contentX, y, half);
                actionButton("Мой баланс", "kebab balance", contentX + half + 12, y, half);
            }
            case "settings" -> {
                actionButton("Купить безлимит · 1500", "kebab unlock", contentX, y, contentW);
                actionButton("Включить / выключить бесплатный режим", "kebab free", contentX, y - 38, contentW);
            }
            default -> { }
        }
    }

    private void actionButton(String label, String command, int x, int y, int width) {
        addRenderableWidget(Button.builder(Component.literal(label), button -> sendCommand(command))
                .bounds(x, y, width, 28).build());
    }

    private void sendCommand(String command) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendCommand(command);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xB9000000);
        drawPanel(graphics);
        drawHeader(graphics);
        drawSidebar(graphics);
        drawContent(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xFF17120F);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + 5, 0xFFFF9A35);
        graphics.fill(panelX + 1, panelY + 5, panelX + panelW - 1, panelY + panelH - 1, 0xFF211914);
        graphics.fill(panelX + 168, panelY + 70, panelX + 169, panelY + panelH - 16, 0xFF493125);
        graphics.fill(panelX + 14, panelY + panelH - 38, panelX + panelW - 14, panelY + panelH - 37, 0xFF493125);
    }

    private void drawHeader(GuiGraphics graphics) {
        graphics.drawString(font, "KEBABCRAFT", panelX + 20, panelY + 18, 0xFFFFB45C, false);
        graphics.drawString(font, "THE STREET FOOD EMPIRE", panelX + 20, panelY + 36, 0xFFB99A7F, false);
        graphics.drawString(font, "1.21.11  ·  NeoForge", panelX + panelW - 150, panelY + 18, 0xFFB99A7F, false);
        graphics.drawString(font, "[ K ] открыть меню", panelX + panelW - 150, panelY + 36, 0xFF8A796D, false);

        int coins = Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.getData(KebabData.COINS);
        int bank = Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.getData(KebabData.BANK);
        boolean premium = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getData(KebabData.PREMIUM);
        boolean free = Minecraft.getInstance().player != null && Minecraft.getInstance().player.getData(KebabData.FREE_MODE);
        String status = premium ? (free ? "БЕЗЛИМИТ: ВКЛ" : "БЕЗЛИМИТ: ВЫКЛ") : "БЕЗЛИМИТ НЕ КУПЛЕН";

        int pillX = panelX + panelW - 292;
        graphics.fill(pillX, panelY + 58, panelX + panelW - 18, panelY + 82, 0xFF34251B);
        graphics.drawString(font, "Монеты " + coins + "  ·  Банк " + bank, pillX + 9, panelY + 66, 0xFFFFD18B, false);
        graphics.drawString(font, status, panelX + 22, panelY + 70, premium && free ? 0xFF8BE0A1 : 0xFFB99A7F, false);
    }

    private void drawSidebar(GuiGraphics graphics) {
        graphics.drawString(font, "МЕНЮ", panelX + 20, panelY + 83, 0xFF8D7969, false);
        for (int i = 0; i < TAB_IDS.length; i++) {
            if (TAB_IDS[i].equals(activeTab)) {
                int y = panelY + 92 + i * 36;
                graphics.fill(panelX + 12, y - 2, panelX + 166, y + 29, 0xFF55331F);
                graphics.fill(panelX + 12, y - 2, panelX + 16, y + 29, 0xFFFF9A35);
            }
        }
    }

    private void drawContent(GuiGraphics graphics) {
        int x = contentX + 8;
        int y = panelY + 100;
        String title;
        String subtitle;
        switch (activeTab) {
            case "shop" -> {
                title = "Кебабная лавка";
                subtitle = "Свежая еда прямо из печи. Покупки добавляются в инвентарь.";
                line(graphics, x, y + 42, "КЛАССИЧЕСКИЙ КЕБАБ", "30 монет · 8 сытости");
                line(graphics, x, y + 82, "ОСТРЫЙ КЕБАБ", "45 монет · 9 сытости");
                line(graphics, x, y + 122, "КОРОЛЕВСКИЙ КЕБАБ", "80 монет · 12 сытости");
                line(graphics, x, y + 162, "ФАЛАФЕЛЬ-РОЛЛ", "25 монет · 7 сытости");
            }
            case "cases" -> {
                title = "Кейсы шаурмастера";
                subtitle = "Открой коробку с сюрпризом. Чем реже награда, тем вкуснее победа.";
                line(graphics, x, y + 50, "ОБЫЧНЫЙ КЕЙС", "120 монет · 2–3 предмета еды");
                line(graphics, x, y + 96, "ДЖЕКПОТ", "Небольшой шанс получить 2 королевских кебаба");
            }
            case "bank" -> {
                title = "Кебаб-банк";
                subtitle = "Перекладывай монеты между кошельком и накопительным счётом.";
                line(graphics, x, y + 50, "КОШЕЛЁК", "Текущий баланс показывается вверху меню.");
                line(graphics, x, y + 96, "БАНК", "Используй кнопки ниже или /kebab bank deposit 100.");
            }
            case "quests" -> {
                title = "Доска заданий";
                subtitle = "Выполняй простые дела и копи монеты на большой безлимит.";
                int kills = Minecraft.getInstance().player == null ? 0 : Minecraft.getInstance().player.getData(KebabData.MOB_KILLS);
                line(graphics, x, y + 48, "ЕЖЕДНЕВНЫЙ БОНУС", "+150 монет один раз за игровой день.");
                line(graphics, x, y + 94, "ОХОТНИК НА МОНСТРОВ", kills + "/10 побед · +3 за монстра, +75 за каждые 10.");
            }
            case "market" -> {
                title = "Городской рынок";
                subtitle = "Раздел для торговли между игроками — место уже готово в интерфейсе.";
                line(graphics, x, y + 52, "ПРИЛАВОК ИГРОКА", "В этой версии доступны магазин и переводы монет.");
                line(graphics, x, y + 98, "БЫСТРЫЙ ПЕРЕВОД", "Команда: /kebab pay <игрок> <сумма>.");
                line(graphics, x, y + 144, "СЛЕДУЮЩИЙ ШАГ", "Полноценные объявления с выставлением предметов.");
            }
            case "duels" -> {
                title = "Кебабные дуэли";
                subtitle = "Арена шаурмистов — раздел интерфейса уже подготовлен.";
                line(graphics, x, y + 52, "СОРЕВНОВАНИЯ", "В этой стартовой версии дуэльный PvP ещё не подключён.");
                line(graphics, x, y + 98, "ЭКОНОМИКА", "Монеты можно зарабатывать, покупать еду и переводить друзьям.");
            }
            case "settings" -> {
                title = "Настройки доступа";
                subtitle = "Один раз купи безлимит за игровые монеты — затем переключай его.";
                line(graphics, x, y + 48, "KEBAB PASS", "1500 монет · открывает бесплатные покупки и кейсы.");
                line(graphics, x, y + 94, "ПЕРЕКЛЮЧАТЕЛЬ", "После покупки включай или отключай бесплатный режим когда угодно.");
                line(graphics, x, y + 140, "КОМАНДЫ", "/kebab unlock  ·  /kebab free  ·  /kebab help");
            }
            default -> {
                title = "Добро пожаловать в KebabCraft!";
                subtitle = "Собери свою кебабную империю: зарабатывай, покупай, открывай кейсы.";
                line(graphics, x, y + 50, "ТВОЯ ЭКОНОМИКА", "Стартовый баланс — 250 монет.");
                line(graphics, x, y + 96, "ЕЖЕДНЕВНЫЙ БОНУС", "Забирай +150 монет один раз за игровой день.");
                line(graphics, x, y + 142, "БОЛЬШАЯ ЦЕЛЬ", "Собери 1500 монет и открой Kebab Pass.");
                line(graphics, x, y + 188, "ОХОТА", "Побеждай монстров: +3 монеты за каждого и бонус за 10.");
            }
        }
        graphics.drawString(font, title, x, y, 0xFFFFC078, false);
        graphics.drawString(font, subtitle, x, y + 20, 0xFFB7A394, false);
    }

    private void line(GuiGraphics graphics, int x, int y, String heading, String body) {
        graphics.fill(x, y - 8, x + Math.max(100, contentW - 24), y + 29, 0xFF2C211A);
        graphics.fill(x, y - 8, x + 3, y + 29, 0xFFB96B30);
        graphics.drawString(font, heading, x + 12, y - 1, 0xFFE9C49C, false);
        graphics.drawString(font, body, x + 12, y + 13, 0xFF9E8B7B, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
