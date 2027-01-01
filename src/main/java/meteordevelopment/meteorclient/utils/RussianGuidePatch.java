/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Подменяет названия и описания модулей русскими инструкциями из assets/meteor-client/ewz/modules_ru.txt. */
public final class RussianGuidePatch {
    private static final Pattern SETTING = Pattern.compile("\\{([^}]+)}");

    private RussianGuidePatch() {
    }

    public static void apply() {
        Map<String, String[]> guides = Lang.load("modules_ru.txt");

        try {
            Field title = Module.class.getDeclaredField("title");
            Field description = Module.class.getDeclaredField("description");
            title.setAccessible(true);
            description.setAccessible(true);

            for (Module module : Modules.get().getAll()) {
                String[] row = guides.get(module.name);
                if (row == null || row.length < 4) continue;

                title.set(module, row[1]);
                description.set(module, "ЧТО ДЕЛАЕТ: " + expand(row[2]) + "\nКАК НАСТРОИТЬ: " + expand(row[3]));
            }
        } catch (ReflectiveOperationException e) {
            MeteorClient.LOG.error("Не удалось применить русификацию модулей", e);
        }
    }

    private static String expand(String text) {
        Matcher matcher = SETTING.matcher(text);
        return matcher.replaceAll(result -> Matcher.quoteReplacement("«" + Lang.setting(result.group(1)) + "»"));
    }
}
