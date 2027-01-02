/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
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
    private String searchQuery = "";

    public ModulesScreen(GuiTheme theme) {
        super(theme, Tabs.get().getFirst());
    }

    @Override
    public void initWidgets() {
        controller = add(new WCategoryController()).widget();

        // Нижняя панель: подсказка, поиск и профили
        WVerticalList bottom = add(new WBottomPanel()).bottom().centerX().pad(8).widget();
        bottom.add(theme.label("ЛКМ — включить. ПКМ — настройки. Уголок окна — изменить размер.").color(theme.textSecondaryColor())).centerX();

        WHorizontalList bar = bottom.add(theme.horizontalList()).centerX().widget();

        WTextBox searchBox = bar.add(theme.textBox(searchQuery, "Поиск модуля...")).minWidth(320).widget();
        searchBox.setFocused(true);
        searchBox.action = () -> {
            searchQuery = searchBox.get().trim();
            reload();
        };

        if (!searchQuery.isEmpty()) {
            WButton clear = bar.add(theme.button("Очистить")).widget();
            clear.action = () -> {
                searchQuery = "";
                reload();
            };
        }

        WButton save = bar.add(theme.button("Скопировать профиль")).widget();
        save.action = this::toClipboard;

        WButton load = bar.add(theme.button("Вставить профиль")).widget();
        load.action = this::fromClipboard;
    }

    @Override
    public void reload() {
        super.reload();
        // clear() удаляет и панель вкладок, поэтому добавляем её заново
        addDirect(theme.topBar()).top().centerX();
    }

    protected WWindow createCategory(WContainer c, Category category, List<Module> moduleList) {
        WWindow w = theme.window(theme.categoryIcons() ? theme.item(category.icon) : null, category.name);
        w.id = category.name;
        w.padding = 0;
        w.spacing = 0;

        c.add(w);
        w.view.scrollOnlyWhenMouseOver = true;
        w.view.hasScrollBar = false;
        w.view.spacing = 0;
        makeResizable(w);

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
        makeResizable(w);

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

    private void makeResizable(WWindow window) {
        window.resizable = true;
        window.bottomReserve = theme.textHeight() * 2 + theme.scale(48);
    }

    /** Подложка под подсказкой и поиском: отдельный слой, поэтому текст модулей не просвечивает. */
    protected class WBottomPanel extends WVerticalList {
        @Override
        public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double p = theme.scale(6);
            renderer.scissorStart(x - p, y - p, width + p * 2, height + p * 2);
            boolean result = super.render(renderer, mouseX, mouseY, delta);
            renderer.scissorEnd();
            return result;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (!(theme instanceof MeteorGuiTheme meteor)) return;

            double p = theme.scale(6);
            renderer.roundedQuad(x - p, y - p, width + p * 2, height + p * 2, meteor.radius(), meteor.headerColor.get());
            renderer.roundedOutline(x - p, y - p, width + p * 2, height + p * 2, meteor.radius(), theme.scale(1), meteor.outlineColor.get());
        }
    }

    protected class WCategoryController extends WContainer {
        public final List<WWindow> windows = new ArrayList<>();

        @Override
        public void init() {
            List<Module> moduleList = new ArrayList<>();
            for (Category category : Modules.loopCategories()) {
                for (Module module : Modules.get().getGroup(category)) {
                    moduleList.add(module);
                }

                if (!moduleList.isEmpty()) {
                    windows.add(createCategory(this, category, moduleList));
                    moduleList.clear();
                }
            }

            if (!searchQuery.isEmpty()) {
                // createSearch сам добавляет окно; повторный add рисовал его дважды
                windows.add(createSearch(this));
            }
        }

        @Override
        protected void onCalculateWidgetPositions() {
            double pad = theme.scale(4);
            double h = theme.scale(48);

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
