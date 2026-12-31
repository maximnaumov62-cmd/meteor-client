/* ============================================================================
 * ЧАСТЬ 2: ModulesScreen.java (Поиск RU/EN и нижняя панель подсказок)
 * ПУТЬ: src/main/java/meteordevelopment/meteorclient/gui/screens/ModulesScreen.java
 * ============================================================================ */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import net.minecraft.nbt.NbtCompound;

import java.util.ArrayList;
import java.util.List;

import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

public class ModulesScreen extends TabScreen {
    private WCategoryController controller;
    private WLabel infoTitle;
    private WLabel infoDesc;
    private String searchQuery = "";

    public ModulesScreen(GuiTheme theme) {
        super(theme, Tabs.get().getFirst());
    }

    @Override
    public void initWidgets() {
        WHorizontalList topSearch = add(theme.horizontalList()).pad(6).widget();
        topSearch.add(theme.label("Поиск: ", true));

        WTextBox searchBox = topSearch.add(theme.textBox(searchQuery, "Введите название или описание (RU / EN)...")).minWidth(320).expandX().widget();
        searchBox.setFocused(true);
        searchBox.action = () -> {
            searchQuery = searchBox.get().trim();
            reload();
        };

        if (!searchQuery.isEmpty()) {
            WButton clearBtn = topSearch.add(theme.button("Очистить")).widget();
            clearBtn.action = () -> {
                searchQuery = "";
                reload();
            };
        }

        controller = add(new WCategoryController()).widget();

        WVerticalList infoBox = add(theme.verticalList()).pad(8).expandX().widget();
        infoBox.add(theme.horizontalSeparator("СПРАВКА ПО МОДУЛЮ")).expandX();
        infoTitle = infoBox.add(theme.label("Наведите или нажмите на модуль, чтобы увидеть инструкцию", true)).expandX().widget();
        infoDesc = infoBox.add(theme.label("Левый клик / касание — включить или выключить. Правый клик / долгое нажатие — открыть настройки ползунков.", false)).expandX().widget();

        WHorizontalList bottomList = add(theme.horizontalList()).pad(4).widget();

        WButton save = bottomList.add(theme.button("Сохранить профиль")).widget();
        save.action = () -> {
            NbtCompound tag = new NbtCompound();
            tag.put("modules", Modules.get().toTag());
            NbtUtils.toClipboard(tag);
        };

        WButton load = bottomList.add(theme.button("Загрузить профиль")).widget();
        load.action = () -> {
            NbtCompound tag = NbtUtils.fromClipboard();
            if (tag != null && tag.contains("modules")) {
                Modules.get().fromTag(tag.getCompound("modules").orElseThrow());
                reload();
            }
        };
    }

    @Override
    protected void init() {
        super.init();
        if (controller != null) controller.refresh();
    }

    protected WWindow createCategory(WContainer c, Category category, List<Module> moduleList) {
        WWindow w = theme.window(category.icon, category.name);
        w.id = category.name;
        w.padding = 0;
        w.spacing = 0;

        if (theme.categoryIcons()) {
            w.beforeHeaderInit = wContainer -> wContainer.add(theme.item(category.icon)).pad(2);
        }

        c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.spacing = 0;

        for (Module module : moduleList) {
            WWidget modWidget = theme.module(module, module.title);
            w.add(modWidget).expandX();
        }

        return w;
    }

    protected WWindow createSearch(WContainer c) {
        WWindow w = theme.window(null, "Результаты поиска");
        w.id = "search-results";
        w.padding = 0;
        w.spacing = 0;

        c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.spacing = 0;

        String q = searchQuery.toLowerCase();

        for (Module module : Modules.get().getAll()) {
            boolean matchesName = module.name.toLowerCase().contains(q)
                || module.title.toLowerCase().contains(q)
                || module.description.toLowerCase().contains(q);

            if (matchesName) {
                w.add(theme.module(module, module.title)).expandX();
            }
        }

        return w;
    }

    protected class WCategoryController extends WContainer {
        public final List<WWindow> windows = new ArrayList<>();
        private Cell<WWindow> searchWindow;

        @Override
        public void init() {
            List<Module> moduleList = new ArrayList<>();
            for (Category category : Modules.loopCategories()) {
                for (Module module : Modules.get().getGroup(category)) {
                    if (!Modules.get().isHidden(module)) {
                        moduleList.add(module);
                    }
                }

                if (!moduleList.isEmpty()) {
                    windows.add(createCategory(this, category, moduleList));
                    moduleList.clear();
                }
            }

            if (!searchQuery.isEmpty()) {
                searchWindow = add(createSearch(this));
            }

            refresh();
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double pad = theme.scale(4);
            double h = theme.scale(40);

            double x = this.x + pad;
            double y = this.y + h;

            for (Cell<?> cell : cells) {
                double windowWidth = getWindowWidth();
                double windowHeight = getWindowHeight();

                if (x + cell.width > windowWidth) {
                    x = x + pad;
                    y += h;
                }

                if (x > windowWidth) {
                    x = windowWidth / 2.0 - cell.width / 2.0;
                    if (x < 0) x = 0;
                }

                if (y > windowHeight) {
                    y = windowHeight / 2.0 - cell.height / 2.0;
                    if (y < 0) y = 0;
                }

                cell.x = x;
                cell.y = y;

                cell.width = cell.widget().width;
                cell.height = cell.widget().height;

                cell.alignWidget();

                x += cell.width + pad;
            }
        }

        public void refresh() {
            for (WWindow window : windows) {
                window.refresh();
            }
        }
    }

    @Override
    public boolean toClipboard() {
        NbtCompound tag = new NbtCompound();
        tag.put("modules", Modules.get().toTag());
        return NbtUtils.toClipboard(tag);
    }

    @Override
    public boolean fromClipboard() {
        NbtCompound tag = NbtUtils.fromClipboard();
        if (tag != null && tag.contains("modules")) {
            Modules.get().fromTag(tag.getCompound("modules").orElseThrow());
            reload();
            return true;
        }
        return false;
    }
}
