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
import meteordevelopment.meteorclient.events.world.TickEvent;

import java.util.ArrayList;
import java.util.List;

public class JumpCircles extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<SettingColor> color = sg.add(new ColorSetting.Builder()
        .name("color").description("Цвет и прозрачность кольца.").defaultValue(new SettingColor(140, 110, 255, 220)).build());
    private final Setting<Double> radius = sg.add(new DoubleSetting.Builder()
        .name("radius").description("Конечный радиус кольца.").defaultValue(1.2).range(0.3, 4).sliderRange(0.3, 3).build());
    private final Setting<Double> thickness = sg.add(new DoubleSetting.Builder()
        .name("thickness").description("Толщина свечения.").defaultValue(0.18).range(0.02, 1).sliderRange(0.02, 0.5).build());
    private final Setting<Integer> lifetime = sg.add(new IntSetting.Builder()
        .name("lifetime").description("Время жизни в тактах.").defaultValue(20).range(5, 80).sliderRange(5, 60).build());

    private static class Circle {
        double x, y, z;
        int age;
    }

    private final List<Circle> circles = new ArrayList<>();
    private boolean wasOnGround;
    private double groundY;

    public JumpCircles() {
        super(Categories.Render, "jump-circles", "Neon circles when you jump.");
    }

    @Override
    public void onDeactivate() {
        circles.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        circles.removeIf(c -> ++c.age >= lifetime.get());
        if (mc.player == null) return;

        boolean onGround = mc.player.isOnGround();

        if (onGround) groundY = mc.player.getY();
        else if (wasOnGround && mc.player.getVelocity().y > 0.1) {
            Circle circle = new Circle();
            circle.x = mc.player.getX();
            circle.y = groundY + 0.02;
            circle.z = mc.player.getZ();
            circles.add(circle);
        }

        wasOnGround = onGround;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        for (Circle c : circles) {
            double progress = Math.min(1, (c.age + event.tickDelta) / lifetime.get());
            double grow = 1 - Math.pow(1 - progress, 3);

            WorldShapes.ring(event.depthRenderer.triangles, c.x, c.y, c.z, radius.get() * grow, thickness.get(), color.get(), 1 - progress);
        }
    }
}
