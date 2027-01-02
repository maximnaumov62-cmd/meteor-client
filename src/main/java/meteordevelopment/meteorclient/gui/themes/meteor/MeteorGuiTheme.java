

package meteordevelopment.meteorclient.gui.themes.meteor;

import meteordevelopment.meteorclient.gui.DefaultSettingsWidgetFactory;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.*;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorDropdown;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorSlider;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorTextBox;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable.*;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.utils.CharFilter;
import meteordevelopment.meteorclient.gui.widgets.*;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WView;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.gui.widgets.input.WDropdown;
import meteordevelopment.meteorclient.gui.widgets.input.WSlider;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.*;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.accounts.Account;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.util.MacWindowUtil;

import static meteordevelopment.meteorclient.MeteorClient.mc;

public class MeteorGuiTheme extends GuiTheme {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors = settings.createGroup("Цвета интерфейса");
    private final SettingGroup sgTextColors = settings.createGroup("Текст");
    private final SettingGroup sgBackgroundColors = settings.createGroup("Фон");
    private final SettingGroup sgOutline = settings.createGroup("Обводка");
    private final SettingGroup sgSeparator = settings.createGroup("Разделители");
    private final SettingGroup sgScrollbar = settings.createGroup("Полоса прокрутки");
    private final SettingGroup sgSlider = settings.createGroup("Слайдеры");
    private final SettingGroup sgStarscript = settings.createGroup("Starscript");

    public final Setting<Double> scale = sgGeneral.add(new DoubleSetting.Builder()
        .name("масштаб-интерфейса")
        .description("Размер всех окон и кнопок. Для экрана iPhone 11 оптимально значение 1.15.")
        .defaultValue(1.15)
        .min(0.75)
        .sliderRange(0.75, 4)
        .onSliderRelease()
        .onChanged(aDouble -> {
            if (mc.currentScreen instanceof WidgetScreen) ((WidgetScreen) mc.currentScreen).invalidate();
        })
        .build()
    );

    public final Setting<Double> cornerRadius = sgGeneral.add(new DoubleSetting.Builder()
        .name("скругление-углов")
        .description("Радиус скругления окон и кнопок. 0 — прямые углы.")
        .defaultValue(8)
        .min(0)
        .sliderRange(0, 14)
        .build()
    );

    public final Setting<AlignmentX> moduleAlignment = sgGeneral.add(new EnumSetting.Builder<AlignmentX>()
        .name("выравнивание-названий")
        .description("Выравнивание названий модулей внутри колонок.")
        .defaultValue(AlignmentX.Left)
        .build()
    );

    public final Setting<Boolean> categoryIcons = sgGeneral.add(new BoolSetting.Builder()
        .name("иконки-вкладок")
        .description("Отображать иконки предметов рядом с названиями категорий.")
        .defaultValue(true)
        .build()
    );

    public final Setting<Boolean> hideHUD = sgGeneral.add(new BoolSetting.Builder()
        .name("скрывать-HUD-в-меню")
        .description("Скрывать игровые элементы интерфейса при открытии меню EWZ.")
        .defaultValue(false)
        .onChanged(v -> {
            if (mc.currentScreen instanceof WidgetScreen) mc.options.hudHidden = v;
        })
        .build()
    );

    public final Setting<SettingColor> accentColor = color("accent", "Основной цвет выделения (#FFFFFF).", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> checkboxColor = color("checkbox", "Цвет активного чекбокса (#FFFFFF).", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> plusColor = color("plus", "Цвет кнопки добавления.", new SettingColor(230, 230, 230));
    public final Setting<SettingColor> minusColor = color("minus", "Цвет кнопки удаления.", new SettingColor(158, 158, 158));
    public final Setting<SettingColor> favoriteColor = color("favorite", "Цвет звезды избранного.", new SettingColor(255, 255, 255));

    public final Setting<SettingColor> textColor = color(sgTextColors, "text", "Основной белый текст (#FFFFFF).", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> textSecondaryColor = color(sgTextColors, "text-secondary-text", "Приглушенный серый текст описаний (#9E9E9E).", new SettingColor(150, 150, 155));
    public final Setting<SettingColor> textHighlightColor = color(sgTextColors, "text-highlight", "Цвет выделения при вводе текста.", new SettingColor(255, 255, 255, 65));
    public final Setting<SettingColor> titleTextColor = color(sgTextColors, "title-text", "Цвет заголовков окон.", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> loggedInColor = color(sgTextColors, "logged-in-text", "Цвет активного аккаунта.", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> placeholderColor = color(sgTextColors, "placeholder", "Цвет подсказки в строке поиска.", new SettingColor(158, 158, 158, 140));

    public final ThreeStateColorSetting backgroundColor = new ThreeStateColorSetting(
            sgBackgroundColors,
            "background",
            new SettingColor(14, 14, 16, 215),
            new SettingColor(34, 34, 38, 235),
            new SettingColor(52, 52, 58, 245)
    );

    public final Setting<SettingColor> moduleBackground = color(sgBackgroundColors, "module-background", "Фон включенного модуля (#161616).", new SettingColor(40, 40, 44, 235));

    public final ThreeStateColorSetting outlineColor = new ThreeStateColorSetting(
            sgOutline,
            "outline",
            new SettingColor(255, 255, 255, 40),
            new SettingColor(255, 255, 255, 90),
            new SettingColor(255, 255, 255, 180)
    );

    public final Setting<SettingColor> separatorText = color(sgSeparator, "separator-text", "Текст разделителя настроек.", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> separatorCenter = color(sgSeparator, "separator-center", "Центр линии разделителя.", new SettingColor(158, 158, 158));
    public final Setting<SettingColor> separatorEdges = color(sgSeparator, "separator-edges", "Края линии разделителя.", new SettingColor(51, 51, 51, 180));

    public final ThreeStateColorSetting scrollbarColor = new ThreeStateColorSetting(
            sgScrollbar,
            "Scrollbar",
            new SettingColor(51, 51, 51, 210),
            new SettingColor(110, 110, 110, 230),
            new SettingColor(255, 255, 255, 255)
    );

    public final ThreeStateColorSetting sliderHandle = new ThreeStateColorSetting(
            sgSlider,
            "slider-handle",
            new SettingColor(220, 220, 220),
            new SettingColor(240, 240, 240),
            new SettingColor(255, 255, 255)
    );

    public final Setting<SettingColor> sliderLeft = color(sgSlider, "slider-left", "Активная шкала ползунка (#FFFFFF).", new SettingColor(255, 255, 255));
    public final Setting<SettingColor> sliderRight = color(sgSlider, "slider-right", "Неактивная шкала ползунка (#333333).", new SettingColor(70, 70, 76));

    private final Setting<SettingColor> starscriptText = color(sgStarscript, "starscript-text", "Текст Starscript.", new SettingColor(255, 255, 255));
    private final Setting<SettingColor> starscriptBraces = color(sgStarscript, "starscript-braces", "Фигурные скобки.", new SettingColor(158, 158, 158));
    private final Setting<SettingColor> starscriptParenthesis = color(sgStarscript, "starscript-parenthesis", "Круглые скобки.", new SettingColor(158, 158, 158));
    private final Setting<SettingColor> starscriptDots = color(sgStarscript, "starscript-dots", "Точки.", new SettingColor(158, 158, 158));
    private final Setting<SettingColor> starscriptCommas = color(sgStarscript, "starscript-commas", "Запятые.", new SettingColor(158, 158, 158));
    private final Setting<SettingColor> starscriptOperators = color(sgStarscript, "starscript-operators", "Операторы.", new SettingColor(220, 220, 220));
    private final Setting<SettingColor> starscriptStrings = color(sgStarscript, "starscript-strings", "Строки.", new SettingColor(240, 240, 240));
    private final Setting<SettingColor> starscriptNumbers = color(sgStarscript, "starscript-numbers", "Числа.", new SettingColor(210, 210, 210));
    private final Setting<SettingColor> starscriptKeywords = color(sgStarscript, "starscript-keywords", "Ключевые слова.", new SettingColor(255, 255, 255));
    private final Setting<SettingColor> starscriptAccessedObjects = color(sgStarscript, "starscript-accessed-objects", "Объекты.", new SettingColor(190, 190, 190));

    public MeteorGuiTheme() {
        super("EWZ");

        settingsFactory = new DefaultSettingsWidgetFactory(this);
    }

    private Setting<SettingColor> color(SettingGroup group, String name, String description, SettingColor color) {
        return group.add(new ColorSetting.Builder()
                .name(name + "-color")
                .description(description)
                .defaultValue(color)
                .build());
    }

    private Setting<SettingColor> color(String name, String description, SettingColor color) {
        return color(sgColors, name, description, color);
    }

    public final Setting<SettingColor> headerColor = color(sgBackgroundColors, "header", "Фон заголовков окон.", new SettingColor(24, 24, 27, 245));

    public double radius() {
        return scale(cornerRadius.get());
    }

    @Override
    public WWindow window(WWidget icon, String title) {
        return w(new WMeteorWindow(icon, title));
    }

    @Override
    public WLabel label(String text, boolean title, double maxWidth) {
        if (maxWidth == 0 && !text.contains("\n")) return w(new WMeteorLabel(text, title));
        return w(new WMeteorMultiLabel(text, title, maxWidth));
    }

    @Override
    public WHorizontalSeparator horizontalSeparator(String text) {
        return w(new WMeteorHorizontalSeparator(text));
    }

    @Override
    public WVerticalSeparator verticalSeparator() {
        return w(new WMeteorVerticalSeparator());
    }

    @Override
    protected WButton button(String text, GuiTexture texture) {
        return w(new WMeteorButton(text, texture));
    }

    @Override
    protected WConfirmedButton confirmedButton(String text, String confirmText, GuiTexture texture) {
        return w(new WMeteorConfirmedButton(text, confirmText, texture));
    }

    @Override
    public WMinus minus() {
        return w(new WMeteorMinus());
    }

    @Override
    public WConfirmedMinus confirmedMinus() {
        return w(new WMeteorConfirmedMinus());
    }

    @Override
    public WPlus plus() {
        return w(new WMeteorPlus());
    }

    @Override
    public WCheckbox checkbox(boolean checked) {
        return w(new WMeteorCheckbox(checked));
    }

    @Override
    public WSlider slider(double value, double min, double max) {
        return w(new WMeteorSlider(value, min, max));
    }

    @Override
    public WTextBox textBox(String text, String placeholder, CharFilter filter, Class<? extends WTextBox.Renderer> renderer) {
        return w(new WMeteorTextBox(text, placeholder, filter, renderer));
    }

    @Override
    public <T> WDropdown<T> dropdown(T[] values, T value) {
        return w(new WMeteorDropdown<>(values, value));
    }

    @Override
    public WTriangle triangle() {
        return w(new WMeteorTriangle());
    }

    @Override
    public WTooltip tooltip(String text) {
        return w(new WMeteorTooltip(text));
    }

    @Override
    public WView view() {
        return w(new WMeteorView());
    }

    @Override
    public WSection section(String title, boolean expanded, WWidget headerWidget) {
        return w(new WMeteorSection(title, expanded, headerWidget));
    }

    @Override
    public WAccount account(WidgetScreen screen, Account<?> account) {
        return w(new WMeteorAccount(screen, account));
    }

    @Override
    public WWidget module(Module module, String title) {
        return w(new WMeteorModule(module, title));
    }

    @Override
    public WQuad quad(Color color) {
        return w(new WMeteorQuad(color));
    }

    @Override
    public WTopBar topBar() {
        return w(new WMeteorTopBar());
    }

    @Override
    public WFavorite favorite(boolean checked) {
        return w(new WMeteorFavorite(checked));
    }

    @Override
    public Color textColor() {
        return textColor.get();
    }

    @Override
    public Color textSecondaryColor() {
        return textSecondaryColor.get();
    }

    @Override
    public Color starscriptTextColor() {
        return starscriptText.get();
    }

    @Override
    public Color starscriptBraceColor() {
        return starscriptBraces.get();
    }

    @Override
    public Color starscriptParenthesisColor() {
        return starscriptParenthesis.get();
    }

    @Override
    public Color starscriptDotColor() {
        return starscriptDots.get();
    }

    @Override
    public Color starscriptCommaColor() {
        return starscriptCommas.get();
    }

    @Override
    public Color starscriptOperatorColor() {
        return starscriptOperators.get();
    }

    @Override
    public Color starscriptStringColor() {
        return starscriptStrings.get();
    }

    @Override
    public Color starscriptNumberColor() {
        return starscriptNumbers.get();
    }

    @Override
    public Color starscriptKeywordColor() {
        return starscriptKeywords.get();
    }

    @Override
    public Color starscriptAccessedObjectColor() {
        return starscriptAccessedObjects.get();
    }

    @Override
    public TextRenderer textRenderer() {
        return TextRenderer.get();
    }

    @Override
    public double scale(double value) {
        double scaled = value * scale.get();

        if (MacWindowUtil.IS_MAC) {
            scaled /= (double) mc.getWindow().getWidth() / mc.getWindow().getFramebufferWidth();
        }

        return scaled;
    }

    @Override
    public boolean categoryIcons() {
        return categoryIcons.get();
    }

    @Override
    public boolean hideHUD() {
        return hideHUD.get();
    }

    public class ThreeStateColorSetting {
        private final Setting<SettingColor> normal, hovered, pressed;

        public ThreeStateColorSetting(SettingGroup group, String name, SettingColor c1, SettingColor c2, SettingColor c3) {
            normal = color(group, name, "Цвет элемента " + name + ".", c1);
            hovered = color(group, "hovered-" + name, "Цвет при наведении / касании.", c2);
            pressed = color(group, "pressed-" + name, "Цвет при нажатии.", c3);
        }

        public SettingColor get() {
            return normal.get();
        }

        public SettingColor get(boolean pressed, boolean hovered, boolean bypassDisableHoverColor) {
            if (pressed) return this.pressed.get();
            return (hovered && (bypassDisableHoverColor || !disableHoverColor)) ? this.hovered.get() : this.normal.get();
        }

        public SettingColor get(boolean pressed, boolean hovered) {
            return get(pressed, hovered, false);
        }
    }
}
