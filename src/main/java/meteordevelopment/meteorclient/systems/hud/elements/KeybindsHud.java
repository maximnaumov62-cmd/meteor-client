/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.systems.hud.elements;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.systems.macros.Macro;
import meteordevelopment.meteorclient.systems.macros.Macros;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.Color;

import java.util.ArrayList;
import java.util.List;

/** Список назначенных клавиш в чёрно-белом стиле. */
public class KeybindsHud extends HudElement {
    public static final HudElementInfo<KeybindsHud> INFO = new HudElementInfo<>(Hud.GROUP, "keybinds", "Список назначенных клавиш.", KeybindsHud::new);

    private static final Color BACKGROUND = new Color(12, 12, 14, 190);
    private static final Color BORDER = new Color(255, 255, 255, 60);
    private static final Color KEY_BACKGROUND = new Color(255, 255, 255, 28);
    private static final Color WHITE = new Color(255, 255, 255, 255);
    private static final Color GRAY = new Color(145, 145, 150, 255);

    private static final double PAD = 6;
    private static final double GAP = 8;
    private static final int DESCRIPTION_LENGTH = 42;

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> showDescription = sgGeneral.add(new BoolSetting.Builder()
        .name("show-description")
        .description("Показывать под названием, что делает бинд.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> onlyActive = sgGeneral.add(new BoolSetting.Builder()
        .name("only-active")
        .description("Показывать только включённые модули.")
        .defaultValue(false)
        .build()
    );

    private final Setting<Boolean> showMacros = sgGeneral.add(new BoolSetting.Builder()
        .name("show-macros")
        .description("Показывать макросы.")
        .defaultValue(true)
        .build()
    );

    private record Row(String name, String key, String status, String description, boolean active) {}

    public KeybindsHud() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        List<Row> rows = collectRows();

        if (rows.isEmpty() && !isInEditor()) {
            setSize(0, 0);
            return;
        }

        double line = renderer.textHeight();
        double rowHeight = line + 6;
        boolean descriptions = showDescription.get();
        String header = "Бинды";

        // Сначала размеры, затем отрисовка
        double width = renderer.textWidth(header);
        double height = PAD * 2 + rowHeight;

        for (Row row : rows) {
            double rowWidth = renderer.textWidth(row.name) + GAP + renderer.textWidth(row.status) + GAP + renderer.textWidth(row.key) + 8;
            if (descriptions) rowWidth = Math.max(rowWidth, renderer.textWidth(row.description));

            width = Math.max(width, rowWidth);
            height += rowHeight + (descriptions ? line + 2 : 0);
        }

        width += PAD * 2;
        setSize(width, height);

        rounded(renderer, x, y, width, height, 8, BORDER);
        rounded(renderer, x + 1, y + 1, width - 2, height - 2, 7, BACKGROUND);

        double top = y + PAD;
        renderer.text(header, x + width / 2 - renderer.textWidth(header) / 2, top, WHITE, false);
        renderer.quad(x + PAD, top + line + 2, width - PAD * 2, 1, BORDER);
        top += rowHeight;

        for (Row row : rows) {
            double keyWidth = renderer.textWidth(row.key) + 8;
            double keyX = x + width - PAD - keyWidth;

            renderer.text(row.name, x + PAD, top + 2, row.active ? WHITE : GRAY, false);
            renderer.text(row.status, keyX - GAP - renderer.textWidth(row.status), top + 2, row.active ? WHITE : GRAY, false);

            rounded(renderer, keyX, top, keyWidth, line + 4, 4, BORDER);
            rounded(renderer, keyX + 1, top + 1, keyWidth - 2, line + 2, 3, KEY_BACKGROUND);
            renderer.text(row.key, keyX + 4, top + 2, WHITE, false);

            top += rowHeight;

            if (descriptions) {
                renderer.text(row.description, x + PAD, top - 2, GRAY, false);
                top += line + 2;
            }
        }
    }

    private List<Row> collectRows() {
        List<Row> rows = new ArrayList<>();

        if (Modules.get() != null) {
            for (Module module : Modules.get().getAll()) {
                if (!module.keybind.isSet() || (onlyActive.get() && !module.isActive())) continue;

                rows.add(new Row(module.title, keyName(module.keybind), module.isActive() ? "ВКЛ" : "выкл", shorten(module.description), module.isActive()));
            }
        }

        if (showMacros.get() && !onlyActive.get() && Macros.get() != null) {
            for (Macro macro : Macros.get()) {
                if (!macro.keybind.get().isSet()) continue;

                List<String> messages = macro.messages.get();
                String action = messages.isEmpty() ? "" : messages.getFirst();

                rows.add(new Row(macro.name.get(), keyName(macro.keybind.get()), "макрос", shorten("Отправляет: " + action), true));
            }
        }

        return rows;
    }

    private static String keyName(Keybind keybind) {
        if (!keybind.isKey()) {
            return switch (keybind.getValue()) {
                case 0 -> "LMB";
                case 1 -> "RMB";
                case 2 -> "MMB";
                default -> "M" + (keybind.getValue() + 1);
            };
        }

        return keybind.toString()
            .replace("Right ", "R")
            .replace("Left ", "L")
            .replace("Control", "Ctrl");
    }

    private static String shorten(String description) {
        String text = description.split("\n", 2)[0].replace("ЧТО ДЕЛАЕТ: ", "");
        return text.length() <= DESCRIPTION_LENGTH ? text : text.substring(0, DESCRIPTION_LENGTH - 1) + "…";
    }

    private static void rounded(HudRenderer renderer, double x, double y, double width, double height, double radius, Color color) {
        double[] p = GuiRenderer.roundedPath(x, y, width, height, radius, true, true);
        double cx = x + width / 2;
        double cy = y + height / 2;

        for (int i = 0; i < p.length; i += 2) {
            int j = (i + 2) % p.length;
            renderer.triangle(cx, cy, p[i], p[i + 1], p[j], p[j + 1], color);
        }
    }
}
