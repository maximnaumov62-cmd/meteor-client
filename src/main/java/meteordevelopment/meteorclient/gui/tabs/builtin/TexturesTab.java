/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.gui.tabs.builtin;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.Tab;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.WindowTabScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WDropdown;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.textures.PackMixer;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class TexturesTab extends Tab {
    private static final String KEEP = "Как в игре";
    private static String lastStatus = "";

    public TexturesTab() {
        super("Текстуры");
    }

    @Override
    public TabScreen createScreen(GuiTheme theme) {
        return new TexturesScreen(theme, this);
    }

    @Override
    public boolean isScreen(Screen screen) {
        return screen instanceof TexturesScreen;
    }

    private static class TexturesScreen extends WindowTabScreen {
        public TexturesScreen(GuiTheme theme, Tab tab) {
            super(theme, tab);
        }

        @Override
        public void initWidgets() {
            Properties config = PackMixer.loadConfig();

            add(theme.horizontalSeparator("Пресеты EWZ")).expandX();
            WDropdown<PackMixer.Preset> preset = add(theme.dropdown(PackMixer.Preset.values(), PackMixer.preset(config))).expandX().widget();
            preset.action = () -> config.setProperty("preset", preset.get().name());

            add(theme.horizontalSeparator("Элементы из ресурс-паков")).expandX();

            List<String> packs = new ArrayList<>();
            packs.add(KEEP);
            packs.addAll(PackMixer.listPacks());
            String[] values = packs.toArray(String[]::new);

            WTable table = add(theme.table()).expandX().minWidth(420).widget();

            for (PackMixer.Category category : PackMixer.Category.values()) {
                table.add(theme.label(category.title));

                String saved = config.getProperty(category.name(), "");
                WDropdown<String> dropdown = table.add(theme.dropdown(values, packs.contains(saved) ? saved : KEEP)).expandCellX().right().widget();
                dropdown.action = () -> config.setProperty(category.name(), dropdown.get().equals(KEEP) ? "" : dropdown.get());

                table.row();
            }

            add(theme.label("Паки кладите в папку resourcepacks (найдено: " + (packs.size() - 1) + ").", 420));
            if (!lastStatus.isEmpty()) add(theme.label(lastStatus, 420));

            WButton apply = add(theme.button("Применить")).expandX().widget();
            apply.action = () -> apply(config);

            WButton reset = add(theme.button("Вернуть стандартные")).expandX().widget();
            reset.action = () -> {
                config.clear();
                apply(config);
            };

            WButton refresh = add(theme.button("Обновить список паков")).expandX().widget();
            refresh.action = this::reload;
        }

        private void apply(Properties config) {
            try {
                List<String> problems = PackMixer.build(config);
                problems.forEach(problem -> ChatUtils.warning("%s", problem));
                lastStatus = problems.isEmpty() ? "Готово: ресурсы перезагружаются." : String.join("\n", problems);
            } catch (Exception | OutOfMemoryError e) {
                MeteorClient.LOG.error("Не удалось собрать пак", e);
                lastStatus = "Ошибка: пак не изменён, подробности в логе.";
            }

            // Перерисовываем, чтобы сброшенный выбор был виден в списках
            reload();
        }
    }
}
