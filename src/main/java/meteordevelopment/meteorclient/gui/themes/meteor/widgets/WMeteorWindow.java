/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;

public class WMeteorWindow extends WWindow implements MeteorWidget {
    public WMeteorWindow(WWidget icon, String title) {
        super(icon, title);
    }

    @Override
    protected WHeader header(WWidget icon) {
        return new WMeteorHeader(icon);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        if (expanded || animProgress > 0) {
            renderer.roundedQuad(x, y + header.height, width, height - header.height, theme().radius(), theme().backgroundColor.get(), false, true);
        }
    }

    @Override
    public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        boolean result = super.render(renderer, mouseX, mouseY, delta);

        // Уголок изменения размера: три точки по диагонали
        if (visible && resizable && expanded) {
            MeteorGuiTheme theme = theme();
            double d = theme.scale(3);
            double right = x + width - theme.scale(5) - d;
            double bottom = y + height - theme.scale(5) - d;

            renderer.roundedQuad(right, bottom, d, d, d / 2, theme.textColor.get());
            renderer.roundedQuad(right - d * 2, bottom, d, d, d / 2, theme.textSecondaryColor.get());
            renderer.roundedQuad(right, bottom - d * 2, d, d, d / 2, theme.textSecondaryColor.get());
        }

        return result;
    }

    private class WMeteorHeader extends WHeader {
        public WMeteorHeader(WWidget icon) {
            super(icon);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            MeteorGuiTheme theme = theme();
            boolean open = expanded || animProgress > 0;

            renderer.roundedQuad(x, y, width, height, theme.radius(), theme.headerColor.get(), true, !open);
            if (open) renderer.quad(x, y + height - theme.scale(1), width, theme.scale(1), theme.outlineColor.get());
        }
    }
}
