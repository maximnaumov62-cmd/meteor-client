/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.systems.hud.elements;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.HudRenderer;
import meteordevelopment.meteorclient.utils.render.VisualTarget;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/** Компактная карточка цели: голова, ник, здоровье и дистанция. */
public class TargetCardHud extends HudElement {
    public static final HudElementInfo<TargetCardHud> INFO = new HudElementInfo<>(Hud.GROUP, "target-card", "Карточка текущей цели.", TargetCardHud::new);

    private static final Color BORDER = new Color(255, 255, 255, 45);
    private static final Color TRACK = new Color(255, 255, 255, 30);
    private static final Color WHITE = new Color(255, 255, 255);
    private static final Color GRAY = new Color(150, 150, 155);

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<SettingColor> background = sg.add(new ColorSetting.Builder()
        .name("background-color").description("Цвет фона карточки.").defaultValue(new SettingColor(12, 12, 16, 215)).build());
    private final Setting<SettingColor> barColor = sg.add(new ColorSetting.Builder()
        .name("bar-color").description("Цвет полоски здоровья.").defaultValue(new SettingColor(255, 255, 255, 255)).build());

    private double shownHealth = 1;

    public TargetCardHud() {
        super(INFO);
    }

    @Override
    public void render(HudRenderer renderer) {
        LivingEntity target = VisualTarget.get();
        if (target == null && isInEditor()) target = mc.player;

        setSize(220, 64);
        if (target == null) return;

        rounded(renderer, x, y, 220, 64, 10, BORDER);
        rounded(renderer, x + 1, y + 1, 218, 62, 9, background.get());

        double health = target.getHealth() + target.getAbsorptionAmount();
        double ratio = Math.max(0, Math.min(1, health / Math.max(1, target.getMaxHealth())));
        shownHealth += (ratio - shownHealth) * Math.min(1, renderer.delta * 10);

        String name = target.getName().getString();
        while (name.length() > 1 && renderer.textWidth(name) > 148) name = name.substring(0, name.length() - 1);

        double textX = x + 64;
        renderer.text(name, textX, y + 9, WHITE, false);
        renderer.text(String.format("%.1f HP  •  %.1f м", health, mc.player == null ? 0 : mc.player.distanceTo(target)), textX, y + 29, GRAY, false, 0.8);

        rounded(renderer, textX, y + 49, 146, 7, 3.5, TRACK);
        if (shownHealth > 0.02) rounded(renderer, textX, y + 49, 146 * shownHealth, 7, 3.5, barColor.get());

        LivingEntity entity = target;
        int headX = x + 8;
        int headY = y + 8;

        renderer.post(() -> {
            PlayerListEntry entry = entity instanceof PlayerEntity && mc.getNetworkHandler() != null
                ? mc.getNetworkHandler().getPlayerListEntry(entity.getUuid())
                : null;

            if (entry != null) {
                float s = 1.0f / mc.getWindow().getScaleFactor();
                PlayerSkinDrawer.draw(renderer.drawContext, entry.getSkinTextures(), (int) (headX * s), (int) (headY * s), (int) (48 * s), -1);
            }
            else renderer.entity(entity, headX, headY, 48, 48, 0, 0);
        });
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
