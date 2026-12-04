package com.elfmcys.yesstevemodel.client.gui;

//#if MC>=260400
import net.minecraft.client.gui.GuiPipeline;
//#else
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
//#endif

/** 跨版本 GUI 管线入口，避免在每个控件中分流。 */
public final class YsmGuiPipelines {
    //#if MC>=260400
    public static final GuiPipeline TEXTURED = GuiPipeline.TEXTURED;
    public static final GuiPipeline GUI = GuiPipeline.DEFAULT;
    //#else
    public static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
    public static final RenderPipeline GUI = RenderPipelines.GUI;
    //#endif

    private YsmGuiPipelines() {}
}
