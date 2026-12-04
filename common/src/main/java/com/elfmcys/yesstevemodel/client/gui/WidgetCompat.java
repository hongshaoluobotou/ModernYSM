package com.elfmcys.yesstevemodel.client.gui;

import net.minecraft.client.gui.components.AbstractWidget;

public final class WidgetCompat {
    private WidgetCompat() {}

    public static boolean isVisible(AbstractWidget widget) {
        //#if MC>=260400
        return widget.isVisible();
        //#else
        return widget.visible;
        //#endif
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        //#if MC>=260400
        widget.setVisible(visible);
        //#else
        widget.visible = visible;
        //#endif
    }
}
