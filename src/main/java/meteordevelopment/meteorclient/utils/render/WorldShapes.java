/*
 * Часть форка EWZ. Лицензия GPL-3.0.
 */

package meteordevelopment.meteorclient.utils.render;

import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.utils.render.color.Color;

/** Светящиеся фигуры в мире. Цвет вершины читается сразу, поэтому один объект Color переиспользуется. */
public final class WorldShapes {
    private static final Color TMP = new Color();

    private WorldShapes() {
    }

    public static int vertex(MeshBuilder mesh, double x, double y, double z, Color color, double alpha) {
        TMP.set(color.r, color.g, color.b, (int) Math.max(0, Math.min(255, color.a * alpha)));
        return mesh.vec3(x, y, z).color(TMP).next();
    }

    /** Горизонтальное кольцо: прозрачное по краям, яркое в середине. */
    public static void ring(MeshBuilder mesh, double x, double y, double z, double radius, double width, Color color, double alpha) {
        int segments = 64;
        double[] radii = { Math.max(0, radius - width), radius, radius + width };
        double[] alphas = { 0, alpha, 0 };

        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;

            for (int band = 0; band < 2; band++) {
                mesh.ensureQuadCapacity();
                mesh.quad(
                    vertex(mesh, x + Math.cos(a1) * radii[band], y, z + Math.sin(a1) * radii[band], color, alphas[band]),
                    vertex(mesh, x + Math.cos(a1) * radii[band + 1], y, z + Math.sin(a1) * radii[band + 1], color, alphas[band + 1]),
                    vertex(mesh, x + Math.cos(a2) * radii[band + 1], y, z + Math.sin(a2) * radii[band + 1], color, alphas[band + 1]),
                    vertex(mesh, x + Math.cos(a2) * radii[band], y, z + Math.sin(a2) * radii[band], color, alphas[band])
                );
            }
        }
    }

    /** Цилиндрический шлейф от кольца до высоты toY, затухающий к концу. */
    public static void trail(MeshBuilder mesh, double x, double y, double toY, double z, double radius, Color color, double alpha) {
        int segments = 64;

        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;
            double x1 = x + Math.cos(a1) * radius, z1 = z + Math.sin(a1) * radius;
            double x2 = x + Math.cos(a2) * radius, z2 = z + Math.sin(a2) * radius;

            mesh.ensureQuadCapacity();
            mesh.quad(
                vertex(mesh, x1, y, z1, color, alpha),
                vertex(mesh, x1, toY, z1, color, 0),
                vertex(mesh, x2, toY, z2, color, 0),
                vertex(mesh, x2, y, z2, color, alpha)
            );
        }
    }

    /**
     * Фигура, всегда повёрнутая к камере.
     *
     * @param points плоский контур x,y в диапазоне -1..1
     * @param right вектор «вправо» камеры
     * @param up вектор «вверх» камеры
     */
    public static void billboard(MeshBuilder mesh, double x, double y, double z, double size, double[] points, double[] right, double[] up, Color color, double centerAlpha, double edgeAlpha) {
        for (int i = 0; i < points.length; i += 2) {
            int j = (i + 2) % points.length;

            mesh.ensureTriCapacity();
            mesh.triangle(
                vertex(mesh, x, y, z, color, centerAlpha),
                vertex(mesh,
                    x + (right[0] * points[i] + up[0] * points[i + 1]) * size,
                    y + (right[1] * points[i] + up[1] * points[i + 1]) * size,
                    z + (right[2] * points[i] + up[2] * points[i + 1]) * size, color, edgeAlpha),
                vertex(mesh,
                    x + (right[0] * points[j] + up[0] * points[j + 1]) * size,
                    y + (right[1] * points[j] + up[1] * points[j + 1]) * size,
                    z + (right[2] * points[j] + up[2] * points[j + 1]) * size, color, edgeAlpha)
            );
        }
    }
}
