/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.util.math.MathHelper;

import static meteordevelopment.meteorclient.MeteorClient.mc;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

public class WMeteorModule extends WPressable implements MeteorWidget {
    private final Module module;
    private final String title;

    private double titleWidth;
    private double animationProgress1;
    private double animationProgress2;

    public WMeteorModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        if (module.isActive()) {
            animationProgress1 = 1;
            animationProgress2 = 1;
        } else {
            animationProgress1 = 0;
            animationProgress2 = 0;
        }
    }

    @Override
    public double pad() {
        return theme.scale(7);
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();

        if (titleWidth == 0) titleWidth = theme.textWidth(title);

        width = pad + titleWidth + pad + theme.scale(16);
        height = pad + theme.textHeight() + pad;
    }

    @Override
    protected void onPressed(int button) {
        if (button == GLFW_MOUSE_BUTTON_LEFT) module.toggle();
        else if (button == GLFW_MOUSE_BUTTON_RIGHT) mc.setScreen(theme.moduleScreen(module));
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();
        double pad = pad();
        double s = theme.scale(1);

        // Плавное приближение к цели с замедлением в конце
        animationProgress1 += ((module.isActive() || mouseOver ? 1 : 0) - animationProgress1) * Math.min(1, delta * 12);
        animationProgress2 += ((module.isActive() ? 1 : 0) - animationProgress2) * Math.min(1, delta * 14);

        if (animationProgress1 > 0.01) {
            renderer.roundedQuad(x + s * 2, y + s, (width - s * 4) * animationProgress1, height - s * 2, theme.radius(), theme.moduleBackground.get());
        }

        if (animationProgress2 > 0.01) {
            renderer.roundedQuad(x + s * 3, y + s * 3 + (height - s * 6) * (1 - animationProgress2) / 2, theme.scale(2.5), (height - s * 6) * animationProgress2, theme.scale(1.25), theme.accentColor.get());
        }

        if (mouseOver || module.isActive()) {
            renderer.roundedOutline(x + s * 2, y + s, width - s * 4, height - s * 2, theme.radius(), s, theme.outlineColor.get());
        }

        double x = this.x + pad + theme.scale(5);
        double w = width - pad * 2;

        String label = title;
        double labelWidth = titleWidth;
        double available = w - theme.scale(5);

        if (labelWidth > available) {
            int length = title.length();
            while (length > 1 && theme.textWidth(title.substring(0, length) + "…") > available) length--;
            label = title.substring(0, length) + "…";
            labelWidth = theme.textWidth(label);
        }

        if (theme.moduleAlignment.get() == AlignmentX.Center) {
            x += w / 2 - labelWidth / 2;
        } else if (theme.moduleAlignment.get() == AlignmentX.Right) {
            x += w - labelWidth;
        }

        Color textCol = module.isActive() ? theme.textColor() : (mouseOver ? theme.textColor() : theme.textSecondaryColor());
        renderer.text(label, x, y + pad, textCol, false);
    }
}
