/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils.textures;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.InputSupplier;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;

import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Собирает пак «EWZ-Mix» из выбранных частей других паков и встроенных пресетов. */
public final class PackMixer {
    public static final String NAME = "EWZ-Mix";
    private static final String ID = "file/" + NAME;
    private static final String TEXTURES = "assets/minecraft/textures/";
    private static final String[] MATERIALS = { "wooden", "stone", "copper", "iron", "golden", "diamond", "netherite" };

    public enum Category {
        Sky("Небо, солнце, луна, облака"),
        Swords("Мечи и копья"),
        Mace("Булава"),
        Tools("Инструменты"),
        Apples("Золотые яблоки"),
        Totem("Тотем бессмертия"),
        Pearl("Эндер-жемчуг"),
        Armor("Броня");

        public final String title;

        Category(String title) {
            this.title = title;
        }

        private boolean matches(String path) {
            if (this == Sky) {
                return path.startsWith(TEXTURES + "environment/")
                    || path.startsWith("assets/minecraft/optifine/sky/")
                    || path.startsWith("assets/fabricskyboxes/");
            }

            if (this == Armor && (path.startsWith(TEXTURES + "entity/equipment/") || path.startsWith(TEXTURES + "models/armor/"))) return true;
            if (!path.startsWith(TEXTURES + "item/")) return false;

            String file = path.substring((TEXTURES + "item/").length()).replace(".mcmeta", "").replace(".png", "");

            return switch (this) {
                case Swords -> file.endsWith("_sword") || file.endsWith("_spear") || file.endsWith("_spear_in_hand");
                case Mace -> file.equals("mace");
                case Tools -> file.endsWith("_pickaxe") || file.endsWith("_axe") || file.endsWith("_shovel") || file.endsWith("_hoe");
                case Apples -> file.endsWith("golden_apple");
                case Totem -> file.equals("totem_of_undying");
                case Pearl -> file.equals("ender_pearl");
                case Armor -> file.endsWith("_helmet") || file.endsWith("_chestplate") || file.endsWith("_leggings") || file.endsWith("_boots");
                default -> false;
            };
        }

        /** Имена предметов, к которым применяются пресеты. */
        private List<String> items() {
            List<String> items = new ArrayList<>();

            switch (this) {
                case Swords -> {
                    for (String m : MATERIALS) Collections.addAll(items, m + "_sword", m + "_spear", m + "_spear_in_hand");
                }
                case Tools -> {
                    for (String m : MATERIALS) Collections.addAll(items, m + "_pickaxe", m + "_axe", m + "_shovel", m + "_hoe");
                }
                case Mace -> items.add("mace");
                case Apples -> items.add("golden_apple");
                case Totem -> items.add("totem_of_undying");
                case Pearl -> items.add("ender_pearl");
                default -> {}
            }

            return items;
        }
    }

    public enum Preset {
        Standard("Стандарт"),
        Short("Короткие мечи (1.8)"),
        Neon("Неоновый контур"),
        Mono("Монохром EWZ"),
        Mini("Мини-предметы");

        private final String title;

        Preset(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private PackMixer() {
    }

    private static Path packsDir() {
        return mc.getResourcePackDir();
    }

    private static Path configFile() {
        return MeteorClient.FOLDER.toPath().resolve("ewz-textures.properties");
    }

    public static Properties loadConfig() {
        Properties config = new Properties();

        if (Files.exists(configFile())) {
            try (Reader reader = Files.newBufferedReader(configFile(), StandardCharsets.UTF_8)) {
                config.load(reader);
            } catch (IOException e) {
                MeteorClient.LOG.error("Не удалось прочитать настройки текстур", e);
            }
        }

        return config;
    }

    public static void saveConfig(Properties config) throws IOException {
        Files.createDirectories(configFile().getParent());

        try (Writer writer = Files.newBufferedWriter(configFile(), StandardCharsets.UTF_8)) {
            config.store(writer, "EWZ textures");
        }
    }

    /** Все паки в папке resourcepacks, кроме собранного нами. */
    public static List<String> listPacks() {
        List<String> names = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(packsDir())) {
            for (Path path : stream) {
                String name = path.getFileName().toString();
                if (name.equals(NAME) || name.equals(NAME + ".tmp")) continue;
                if (Files.isDirectory(path) || name.toLowerCase(Locale.ROOT).endsWith(".zip")) names.add(name);
            }
        } catch (IOException e) {
            MeteorClient.LOG.error("Не удалось прочитать папку resourcepacks", e);
        }

        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * Собирает пак во временную папку и только потом подменяет им рабочий.
     *
     * @return список проблем для показа игроку; сломанный выбор сбрасывается в конфиге
     */
    public static List<String> build(Properties config) throws IOException {
        List<String> problems = new ArrayList<>();
        Path out = packsDir().resolve(NAME);
        Path temp = packsDir().resolve(NAME + ".tmp");
        PackGuard.delete(temp);
        Files.createDirectories(temp);

        boolean changed = false;

        for (Category category : Category.values()) {
            String source = config.getProperty(category.name(), "");
            if (source.isEmpty()) continue;

            int copied = 0;

            try {
                Path pack = packsDir().resolve(source);
                if (Files.exists(pack)) copied = copy(pack, category, temp);
            } catch (Exception | OutOfMemoryError e) {
                MeteorClient.LOG.error("Не удалось прочитать пак {}", source, e);
            }

            if (copied == 0) {
                config.remove(category.name());
                problems.add("«" + category.title + "»: в паке " + source + " нет пригодных файлов, выбор сброшен.");
            }
            else {
                changed = true;

                if (category == Category.Sky) {
                    convertOldSky(temp);

                    if (!Files.exists(temp.resolve(TEXTURES + "environment")) && Files.exists(temp.resolve("assets/minecraft/optifine/sky"))) {
                        problems.add("В паке только небо OptiFine: без мода на скайбоксы оно не видно.");
                    }
                }
            }
        }

        Preset preset = preset(config);

        if (preset != Preset.Standard) {
            for (Category category : Category.values()) {
                for (String item : category.items()) {
                    try {
                        changed |= applyPreset(preset, category, item, temp);
                    } catch (Exception | OutOfMemoryError e) {
                        MeteorClient.LOG.error("Пропущена текстура {}", item, e);
                        Files.deleteIfExists(temp.resolve(TEXTURES + "item/" + item + ".png"));
                        problems.add("Пропущен предмет " + item + ": повреждённая текстура.");
                    }
                }
            }
        }

        if (changed) {
            Files.writeString(temp.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Сборка EWZ\",\"min_format\":75,\"max_format\":75}}", StandardCharsets.UTF_8);
            Files.writeString(temp.resolve(PackGuard.VERSION_FILE), PackGuard.VERSION);
        }

        saveConfig(config);
        PackGuard.delete(out);

        if (changed) {
            Files.move(temp, out);
            PackGuard.arm();
        }
        else PackGuard.delete(temp);

        try {
            enable(changed);
        } catch (Exception e) {
            MeteorClient.LOG.error("Не удалось включить пак", e);
            PackGuard.delete(out);
            problems.add("Не удалось включить пак, изменения отменены.");
        }

        return problems;
    }

    public static Preset preset(Properties config) {
        try {
            return Preset.valueOf(config.getProperty("preset", Preset.Standard.name()));
        } catch (IllegalArgumentException e) {
            return Preset.Standard;
        }
    }

    private static void enable(boolean add) {
        ResourcePackManager manager = mc.getResourcePackManager();
        manager.scanPacks();

        List<String> before = new ArrayList<>(manager.getEnabledIds());
        List<String> after = new ArrayList<>(before);
        after.remove(ID);
        if (add) after.add(ID); // последний в списке имеет высший приоритет

        manager.setEnabledProfiles(after);
        mc.options.refreshResourcePacks(manager);

        // Если список не изменился, игра сама не перечитает файлы
        if (before.equals(after)) mc.reloadResources();
    }

    private interface Source {
        InputStream open() throws IOException;
    }

    private static final int MAX_FILE = 32 * 1024 * 1024;
    private static final int MAX_SIDE = 4096;

    private static int copy(Path pack, Category category, Path out) throws IOException {
        Map<String, Source> files = new HashMap<>();
        Map<String, Integer> depth = new HashMap<>();

        if (Files.isDirectory(pack)) {
            try (var walk = Files.walk(pack, 12)) {
                for (Path file : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                    String name = pack.relativize(file).toString().replace('\\', '/');
                    index(files, depth, name, () -> Files.newInputStream(file));
                }
            }

            return extract(files, category, out);
        }

        try (ZipFile zip = new ZipFile(pack.toFile())) {
            for (ZipEntry entry : Collections.list(zip.entries())) {
                if (!entry.isDirectory()) index(files, depth, entry.getName(), () -> zip.getInputStream(entry));
            }

            return extract(files, category, out);
        }
    }

    /** Отрезает лишние корневые папки перед assets/ или mcpatcher/ и приводит пути к одному виду. */
    private static void index(Map<String, Source> files, Map<String, Integer> depth, String name, Source source) {
        if (name.startsWith("__MACOSX/")) return;

        String slashed = "/" + name;
        int at = slashed.indexOf("/assets/");
        String path;

        if (at >= 0) path = slashed.substring(at + 1);
        else {
            at = slashed.indexOf("/mcpatcher/sky/");
            if (at < 0) return;
            path = "assets/minecraft/" + slashed.substring(at + 1);
        }

        path = path.replace("assets/minecraft/mcpatcher/sky/", "assets/minecraft/optifine/sky/");

        // Если одинаковый файл лежит в нескольких местах, берём ближайший к корню
        Integer previous = depth.get(path);

        if (previous == null || at < previous) {
            files.put(path, source);
            depth.put(path, at);
        }
    }

    private static int extract(Map<String, Source> files, Category category, Path out) {
        int count = 0;

        for (Map.Entry<String, Source> file : files.entrySet()) {
            String path = file.getKey();
            if (!category.matches(path)) continue;

            try (InputStream in = file.getValue().open()) {
                byte[] data = in.readNBytes(MAX_FILE + 1);
                validate(path, data);
                write(out, path, data);
                count++;
            } catch (Exception | OutOfMemoryError e) {
                MeteorClient.LOG.error("Пропущен повреждённый файл {}", path, e);
            }
        }

        return count;
    }

    private static void validate(String path, byte[] data) throws IOException {
        if (data.length > MAX_FILE) throw new IOException("Файл слишком большой");

        String lower = path.toLowerCase(Locale.ROOT);

        if (lower.endsWith(".png")) {
            // Размер проверяется по заголовку до распаковки, чтобы не исчерпать память телефона
            if (data.length < 24 || data[1] != 'P' || data[2] != 'N' || data[3] != 'G') throw new IOException("Это не PNG");

            ByteBuffer header = ByteBuffer.wrap(data, 16, 8);
            int width = header.getInt();
            int height = header.getInt();
            if (width <= 0 || height <= 0 || width > MAX_SIDE || height > MAX_SIDE) throw new IOException("Недопустимый размер " + width + "x" + height);

            try (NativeImage image = NativeImage.read(new ByteArrayInputStream(data))) {
                if (image.getWidth() != width) throw new IOException("Повреждённое изображение");
            }
        }
        else if (lower.endsWith(".mcmeta") || lower.endsWith(".json")) {
            if (!JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).isJsonObject()) throw new IOException("Повреждённый JSON");
        }
    }

    private static void write(Path out, String path, byte[] data) throws IOException {
        // Старое расположение брони переносим в новое
        String legacy = TEXTURES + "models/armor/";

        if (path.startsWith(legacy) && path.contains("_layer_")) {
            String file = path.substring(legacy.length());
            String material = file.substring(0, file.indexOf("_layer_"));
            String folder = file.contains("_layer_2") ? "humanoid_leggings/" : "humanoid/";
            if (material.equals("turtle")) material = "turtle_scute";

            if (!file.contains("overlay")) path = TEXTURES + "entity/equipment/" + folder + material + ".png";
        }

        Path target = out.resolve(path).normalize();
        if (!target.startsWith(out)) throw new IOException("Опасный путь в архиве");

        Files.createDirectories(target.getParent());
        Files.write(target, data);
    }

    /** Паки для старых версий хранят солнце и луну не там, где их ищет 1.21.11. */
    private static void convertOldSky(Path out) {
        Path environment = out.resolve(TEXTURES + "environment");
        Path celestial = environment.resolve("celestial");

        try {
            Path sun = environment.resolve("sun.png");

            if (Files.exists(sun) && !Files.exists(celestial.resolve("sun.png"))) {
                Files.createDirectories(celestial);
                Files.copy(sun, celestial.resolve("sun.png"));
            }

            Path phases = environment.resolve("moon_phases.png");
            if (!Files.exists(phases)) return;

            String[] names = { "full_moon", "waning_gibbous", "third_quarter", "waning_crescent", "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous" };
            Files.createDirectories(celestial.resolve("moon"));

            try (InputStream in = Files.newInputStream(phases); NativeImage sheet = NativeImage.read(in)) {
                int width = sheet.getWidth() / 4;
                int height = sheet.getHeight() / 2;

                for (int i = 0; i < names.length; i++) {
                    Path target = celestial.resolve("moon/" + names[i] + ".png");
                    if (Files.exists(target)) continue;

                    try (NativeImage phase = new NativeImage(width, height, true)) {
                        for (int y = 0; y < height; y++) {
                            for (int x = 0; x < width; x++) phase.setColorArgb(x, y, sheet.getColorArgb(i % 4 * width + x, i / 4 * height + y));
                        }

                        phase.writeTo(target);
                    }
                }
            }
        } catch (Exception | OutOfMemoryError e) {
            MeteorClient.LOG.error("Не удалось преобразовать старое небо", e);
        }
    }

    private static boolean applyPreset(Preset preset, Category category, String item, Path out) throws IOException {
        // Короткий клинок касается только мечей и копий
        if (preset == Preset.Short && category != Category.Swords) return false;
        // Мини-размер не трогает оружие
        if (preset == Preset.Mini && (category == Category.Swords || category == Category.Mace)) return false;

        String path = TEXTURES + "item/" + item + ".png";
        Path target = out.resolve(path);

        InputStream in;

        if (Files.exists(target)) in = Files.newInputStream(target);
        else {
            InputSupplier<InputStream> supplier = mc.getDefaultResourcePack()
                .open(ResourceType.CLIENT_RESOURCES, Identifier.ofVanilla("textures/item/" + item + ".png"));
            if (supplier == null) return false;
            in = supplier.get();
        }

        try (in; NativeImage source = NativeImage.read(in); NativeImage result = transform(preset, source)) {
            Files.createDirectories(target.getParent());
            result.writeTo(target);
        }

        return true;
    }

    private static NativeImage transform(Preset preset, NativeImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        int upscale = width < 64 ? 4 : 1;
        int frame = width * upscale; // анимированные текстуры идут кадрами по вертикали
        NativeImage result = new NativeImage(width * upscale, height * upscale, true);

        double scale = preset == Preset.Short ? 0.7 : preset == Preset.Mini ? 0.6 : 1;

        for (int y = 0; y < result.getHeight(); y++) {
            for (int x = 0; x < result.getWidth(); x++) {
                double localX = x + 0.5;
                double localY = (y % frame) + 0.5;

                // Меч уменьшается к рукояти (левый нижний угол), остальное к центру
                double anchorX = preset == Preset.Short ? 0 : frame / 2.0;
                double anchorY = preset == Preset.Short ? frame : frame / 2.0;
                int sx = (int) Math.floor((anchorX + (localX - anchorX) / scale) / upscale);
                int sy = (int) Math.floor((anchorY + (localY - anchorY) / scale) / upscale);

                int frameTop = (y / frame) * width;
                int color = 0;

                if (sx >= 0 && sy >= 0 && sx < width && sy < width && frameTop + sy < height) {
                    color = source.getColorArgb(sx, frameTop + sy);
                }

                if (preset == Preset.Mono) color = mono(color);
                result.setColorArgb(x, y, color);
            }
        }

        if (preset == Preset.Neon) outline(result, Math.max(1, frame / 32));
        return result;
    }

    private static int mono(int argb) {
        int gray = (int) (((argb >> 16) & 255) * 0.299 + ((argb >> 8) & 255) * 0.587 + (argb & 255) * 0.114);
        gray = Math.max(0, Math.min(255, (int) ((gray - 128) * 1.35 + 140)));
        return (argb & 0xFF000000) | (gray << 16) | (gray << 8) | gray;
    }

    private static void outline(NativeImage image, int thickness) {
        int width = image.getWidth();
        int height = image.getHeight();
        boolean[] solid = new boolean[width * height];

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) solid[y * width + x] = (image.getColorArgb(x, y) >>> 24) > 40;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (solid[y * width + x]) continue;

                for (int dy = -thickness; dy <= thickness; dy++) {
                    for (int dx = -thickness; dx <= thickness; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < width && ny < height && solid[ny * width + nx]) image.setColorArgb(x, y, 0xFF7DF9FF);
                    }
                }
            }
        }
    }
}
