/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils.textures;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.utils.PreInit;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Не даёт сломанному паку зациклить вылеты. try-catch не ловит падение самой игры при загрузке
 * ресурсов, поэтому ставится метка: если прошлый запуск не дожил до её снятия, пак удаляется.
 */
public final class PackGuard {
    /** Версия формата сборки. Паки, собранные старым кодом, удаляются. */
    static final String VERSION_FILE = "ewz-version.txt";
    static final String VERSION = "2";

    private static int ticks;
    private static boolean armed;
    private static String notice;

    private PackGuard() {
    }

    private static Path marker() {
        return MeteorClient.FOLDER.toPath().resolve("ewz-textures.loading");
    }

    /** Вызывается из точки входа Fabric, до того как игра начнёт читать ресурс-паки. */
    public static void onStartup() {
        try {
            Path pack = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(PackMixer.NAME);

            if (!Files.exists(pack)) {
                Files.deleteIfExists(marker());
                return;
            }

            boolean crashed = Files.exists(marker());
            Path version = pack.resolve(VERSION_FILE);
            boolean outdated = !Files.exists(version) || !Files.readString(version).trim().equals(VERSION);

            if (crashed || outdated) {
                delete(pack);
                Files.deleteIfExists(MeteorClient.FOLDER.toPath().resolve("ewz-textures.properties"));
                Files.deleteIfExists(marker());
                notice = crashed
                    ? "Прошлый запуск с паком EWZ-Mix не завершил загрузку. Пак отключён, выбор сброшен."
                    : "Старый пак EWZ-Mix удалён. Соберите его заново во вкладке «Текстуры».";
                MeteorClient.LOG.warn(notice);
            }
            else arm();
        } catch (Exception e) {
            MeteorClient.LOG.error("Ошибка проверки пака EWZ-Mix", e);
        }
    }

    /** Ставит метку; она снимется после 10 секунд нормальной работы. */
    static void arm() throws IOException {
        Files.createDirectories(marker().getParent());
        Files.writeString(marker(), "loading");
        armed = true;
        ticks = 0;
    }

    @PreInit
    public static void init() {
        MeteorClient.EVENT_BUS.subscribe(PackGuard.class);
    }

    @EventHandler
    private static void onTick(TickEvent.Post event) {
        if (notice != null && mc.world != null) {
            ChatUtils.warning("%s", notice);
            notice = null;
        }

        // Пока идёт перезагрузка ресурсов, тики не считаются
        if (!armed || mc.getOverlay() != null || ++ticks < 200) return;

        try {
            Files.deleteIfExists(marker());
        } catch (IOException e) {
            MeteorClient.LOG.error("Не удалось снять метку загрузки", e);
        }

        armed = false;
    }

    static void delete(Path path) throws IOException {
        if (!Files.exists(path)) return;

        try (var files = Files.walk(path)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }
}
