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

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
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
                if (name.equals(NAME)) continue;
                if (Files.isDirectory(path) || name.toLowerCase(Locale.ROOT).endsWith(".zip")) names.add(name);
            }
        } catch (IOException e) {
            MeteorClient.LOG.error("Не удалось прочитать папку resourcepacks", e);
        }

        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static void build(Properties config) throws IOException {
        Path out = packsDir().resolve(NAME);
        delete(out);
        Files.createDirectories(out);

        boolean changed = false;

        for (Category category : Category.values()) {
            String source = config.getProperty(category.name(), "");
            if (source.isEmpty()) continue;

            Path pack = packsDir().resolve(source);
            if (!Files.exists(pack)) continue;

            changed |= copy(pack, category, out) > 0;
        }

        Preset preset = preset(config);

        if (preset != Preset.Standard) {
            for (Category category : Category.values()) {
                for (String item : category.items()) changed |= applyPreset(preset, category, item, out);
            }
        }

        if (changed) {
            Files.writeString(out.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"Сборка EWZ\",\"min_format\":75,\"max_format\":75}}", StandardCharsets.UTF_8);
        }
        else delete(out);

        enable(changed);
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

    private static int copy(Path pack, Category category, Path out) throws IOException {
        int count = 0;

        if (Files.isDirectory(pack)) {
            try (var files = Files.walk(pack)) {
                for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                    String path = pack.relativize(file).toString().replace('\\', '/');
                    if (!category.matches(path)) continue;

                    try (InputStream in = Files.newInputStream(file)) {
                        write(out, path, in);
                        count++;
                    }
                }
            }

            return count;
        }

        try (ZipFile zip = new ZipFile(pack.toFile())) {
            // Некоторые архивы содержат пак во вложенной папке
            String prefix = "";
            int best = Integer.MAX_VALUE;

            for (ZipEntry entry : Collections.list(zip.entries())) {
                String name = entry.getName();

                if ((name.equals("pack.mcmeta") || name.endsWith("/pack.mcmeta")) && name.length() < best) {
                    best = name.length();
                    prefix = name.substring(0, name.length() - "pack.mcmeta".length());
                }
            }

            for (ZipEntry entry : Collections.list(zip.entries())) {
                if (entry.isDirectory() || !entry.getName().startsWith(prefix)) continue;

                String path = entry.getName().substring(prefix.length());
                if (!category.matches(path)) continue;

                try (InputStream in = zip.getInputStream(entry)) {
                    write(out, path, in);
                    count++;
                }
            }
        }

        return count;
    }

    private static void write(Path out, String path, InputStream in) throws IOException {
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
        if (!target.startsWith(out)) return; // защита от путей вида ../ в архиве

        Files.createDirectories(target.getParent());
        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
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

    private static void delete(Path path) throws IOException {
        if (!Files.exists(path)) return;

        try (var files = Files.walk(path)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }
}
