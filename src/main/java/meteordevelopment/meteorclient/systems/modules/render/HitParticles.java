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
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import net.minecraft.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class HitParticles extends Module {
    public enum Shape {
        Hearts("Сердечки"), Stars("Звёздочки"), Sparks("Искры"), Orbs("Сферы");

        private final String title;

        Shape(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Shape> shape = sg.add(new EnumSetting.Builder<Shape>()
        .name("particle-shape").description("Форма частиц.").defaultValue(Shape.Hearts).build());
    private final Setting<SettingColor> color = sg.add(new ColorSetting.Builder()
        .name("color").description("Цвет и прозрачность частиц.").defaultValue(new SettingColor(255, 255, 255, 230)).build());
    private final Setting<Integer> count = sg.add(new IntSetting.Builder()
        .name("count").description("Сколько частиц за удар.").defaultValue(12).range(1, 60).sliderRange(1, 40).build());
    private final Setting<Double> size = sg.add(new DoubleSetting.Builder()
        .name("particle-size").description("Размер частиц.").defaultValue(0.1).range(0.02, 0.5).sliderRange(0.02, 0.3).build());
    private final Setting<Double> spread = sg.add(new DoubleSetting.Builder()
        .name("spread").description("Сила разлёта.").defaultValue(0.15).range(0.01, 1).sliderRange(0.01, 0.5).build());
    private final Setting<Double> gravity = sg.add(new DoubleSetting.Builder()
        .name("gravity").description("Как быстро частицы падают.").defaultValue(0.01).range(0, 0.1).sliderRange(0, 0.05).build());
    private final Setting<Integer> lifetime = sg.add(new IntSetting.Builder()
        .name("lifetime").description("Время жизни в тактах (20 = 1 секунда).").defaultValue(24).range(5, 100).sliderRange(5, 60).build());
    private final Setting<Boolean> throughWalls = sg.add(new BoolSetting.Builder()
        .name("through-walls").description("Показывать сквозь блоки.").defaultValue(false).build());

    private static class Particle {
        double x, y, z, px, py, pz, vx, vy, vz;
        int age;
    }

    private static final double[] CIRCLE = polygon(14, 1, 1);
    private final List<Particle> particles = new ArrayList<>();

    public HitParticles() {
        super(Categories.Render, "hit-particles", "Glowing particles on hit.");
    }

    @Override
    public void onDeactivate() {
        particles.clear();
    }

    @EventHandler
    private void onAttack(AttackEntityEvent event) {
        if (!(event.entity instanceof LivingEntity entity)) return;

        ThreadLocalRandom random = ThreadLocalRandom.current();
        double s = spread.get();

        for (int i = 0; i < count.get() && particles.size() < 400; i++) {
            Particle p = new Particle();
            p.x = p.px = entity.getX();
            p.y = p.py = entity.getY() + entity.getHeight() * 0.6;
            p.z = p.pz = entity.getZ();
            p.vx = random.nextDouble(-s, s);
            p.vy = random.nextDouble(-s * 0.3, s);
            p.vz = random.nextDouble(-s, s);
            particles.add(p);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        particles.removeIf(p -> ++p.age >= lifetime.get());

        for (Particle p : particles) {
            p.px = p.x;
            p.py = p.y;
            p.pz = p.z;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vx *= 0.9;
            p.vz *= 0.9;
            p.vy = p.vy * 0.96 - gravity.get();
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (particles.isEmpty()) return;

        double yaw = Math.toRadians(mc.gameRenderer.getCamera().getYaw());
        double pitch = Math.toRadians(mc.gameRenderer.getCamera().getPitch());
        double[] right = { -Math.cos(yaw), 0, -Math.sin(yaw) };
        double[] up = { -Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch) };

        MeshBuilder mesh = (throughWalls.get() ? event.renderer : event.depthRenderer).triangles;
        double[] outline = outline(shape.get());

        for (Particle p : particles) {
            double t = event.tickDelta;
            double x = p.px + (p.x - p.px) * t;
            double y = p.py + (p.y - p.py) * t;
            double z = p.pz + (p.z - p.pz) * t;
            double life = Math.max(0, 1 - (p.age + t) / lifetime.get());

            // Мягкое свечение, затем сама фигура
            WorldShapes.billboard(mesh, x, y, z, size.get() * 2.4, CIRCLE, right, up, color.get(), life * 0.35, 0);
            WorldShapes.billboard(mesh, x, y, z, size.get(), outline, right, up, color.get(), life, life * 0.75);
        }
    }

    private static double[] outline(Shape shape) {
        return switch (shape) {
            case Hearts -> heart();
            case Stars -> polygon(10, 1, 0.45);
            case Sparks -> polygon(8, 1.4, 0.2);
            case Orbs -> CIRCLE;
        };
    }

    private static double[] polygon(int points, double outer, double inner) {
        double[] result = new double[points * 2];

        for (int i = 0; i < points; i++) {
            double a = Math.PI / 2 + Math.PI * 2 * i / points;
            double r = i % 2 == 0 ? outer : inner;
            result[i * 2] = Math.cos(a) * r;
            result[i * 2 + 1] = Math.sin(a) * r;
        }

        return result;
    }

    private static double[] heart() {
        double[] result = new double[48];

        for (int i = 0; i < 24; i++) {
            double t = Math.PI * 2 * i / 24;
            result[i * 2] = Math.pow(Math.sin(t), 3);
            result[i * 2 + 1] = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16;
        }

        return result;
    }
}
