/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils;

import meteordevelopment.meteorclient.MeteorClient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Русские подписи настроек. Меняется только отображаемый текст, ключи конфигов остаются прежними. */
public final class Lang {
    private static final Map<String, String[]> SETTINGS = load("settings_ru.txt");
    private static final Map<String, String[]> GROUPS = load("groups_ru.txt");
    private static final Map<String, String[]> HUD = load("hud_ru.txt");

    private Lang() {
    }

    public static String setting(String name) {
        String[] row = SETTINGS.get(name);
        return row != null ? row[1] : Utils.nameToTitle(name);
    }

    public static String group(String name) {
        String[] row = GROUPS.get(name);
        return row != null ? row[1] : name;
    }

    public static String hudTitle(String name) {
        String[] row = HUD.get(name);
        return row != null ? row[1] : Utils.nameToTitle(name);
    }

    public static String hudDescription(String name, String fallback) {
        String[] row = HUD.get(name);
        return row != null && row.length > 2 ? row[2] : fallback;
    }

    /** Перевод значения выпадающего списка; само значение в конфиге не меняется. */
    public static String value(Object value) {
        String text = String.valueOf(value);

        return switch (text) {
            case "Left" -> "Слева";
            case "Center" -> "По центру";
            case "Right" -> "Справа";
            case "Top" -> "Сверху";
            case "Bottom" -> "Снизу";
            case "Auto" -> "Авто";
            case "Both" -> "Оба";
            case "Lines" -> "Линии";
            case "Sides" -> "Грани";
            case "Normal" -> "Обычный";
            case "Always" -> "Всегда";
            case "Never" -> "Никогда";
            case "None" -> "Нет";
            default -> text;
        };
    }

    /** Читает таблицу вида «ключ|значение|...» из ресурсов мода. */
    public static Map<String, String[]> load(String file) {
        Map<String, String[]> map = new HashMap<>();
        String path = "/assets/" + MeteorClient.MOD_ID + "/ewz/" + file;

        try (InputStream in = Lang.class.getResourceAsStream(path)) {
            if (in == null) {
                MeteorClient.LOG.warn("Не найден файл перевода {}", path);
                return map;
            }

            new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines()
                .filter(line -> !line.isBlank() && !line.startsWith("#"))
                .forEach(line -> {
                    String[] row = line.split("\\|");
                    if (row.length > 1) map.put(row[0], row);
                });
        } catch (IOException e) {
            MeteorClient.LOG.error("Ошибка чтения перевода {}", path, e);
        }

        return map;
    }
}
