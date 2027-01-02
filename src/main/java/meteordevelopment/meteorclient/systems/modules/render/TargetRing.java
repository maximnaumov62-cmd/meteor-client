/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.systems.modules.render;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.WorldShapes;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.meteorclient.utils.render.VisualTarget;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

public class TargetRing extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<SettingColor> color = sg.add(new ColorSetting.Builder()
        .name("color").description("Цвет и прозрачность кольца.").defaultValue(new SettingColor(140, 110, 255, 230)).build());
    private final Setting<Double> speed = sg.add(new DoubleSetting.Builder()
        .name("animation-speed").description("Скорость движения кольца.").defaultValue(1).range(0.1, 4).sliderRange(0.1, 3).build());
    private final Setting<Double> thickness = sg.add(new DoubleSetting.Builder()
        .name("thickness").description("Толщина свечения.").defaultValue(0.08).range(0.02, 0.4).sliderRange(0.02, 0.3).build());
    private final Setting<Boolean> throughWalls = sg.add(new BoolSetting.Builder()
        .name("through-walls").description("Показывать сквозь блоки.").defaultValue(false).build());

    public TargetRing() {
        super(Categories.Render, "target-ring", "Glowing ring around the current target.");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        LivingEntity target = VisualTarget.get();
        if (target == null || target == mc.player) return;

        double x = MathHelper.lerp(event.tickDelta, target.lastRenderX, target.getX());
        double y = MathHelper.lerp(event.tickDelta, target.lastRenderY, target.getY());
        double z = MathHelper.lerp(event.tickDelta, target.lastRenderZ, target.getZ());

        double time = System.currentTimeMillis() / 1000.0 * speed.get() * 3;
        double height = target.getHeight();
        double ringY = y + height * (0.5 + 0.5 * Math.sin(time));
        double trailY = MathHelper.clamp(ringY - Math.cos(time) * height * 0.3, y, y + height);
        double radius = target.getWidth() * 0.9;

        var mesh = (throughWalls.get() ? event.renderer : event.depthRenderer).triangles;

        WorldShapes.ring(mesh, x, ringY, z, radius, thickness.get(), color.get(), 1);
        WorldShapes.trail(mesh, x, ringY, trailY, z, radius, color.get(), 0.45);
    }
}
