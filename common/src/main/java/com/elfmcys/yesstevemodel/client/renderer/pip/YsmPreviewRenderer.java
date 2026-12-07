package com.elfmcys.yesstevemodel.client.renderer.pip;

import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

/**
 * YSM 自定义 PiP 实体渲染器，沿用 {@code GuiEntityRenderer} 的提交方式与灯光。
 *
 * <p>一个实例只服务一个预览 key（由 {@link YsmPreviewRendererPool} 分配），
 * 因此每个预览拥有独立纹理，互不覆盖（根因见 {@link YsmPreviewRenderState} 类注释）。</p>
 */
public class YsmPreviewRenderer extends PictureInPictureRenderer<YsmPreviewRenderState> {

    /** 预览装饰与模型统一使用全亮光值（1.20.1 三处 renderSingleBlock/dispatcher.render 均传 15728880）。 */
    private static final int LIGHT_COORDS = 15728880;

    private static BlockModelResolver blockModelResolver;

    private final EntityRenderDispatcher entityRenderDispatcher;

    private boolean usedOnThisFrame;

    /** 本帧 GUI 缩放（{@link #prepare} 传入），用于把顶点包围盒从纹理像素换算回 GUI 像素。 */
    private float guiScale = 1;
    private int textureWidth, textureHeight;
    private YsmPreviewRenderState originalState;

    static int resolutionPercent() {
        return GeneralConfig.PREVIEW_RESOLUTION == null ? 100 : GeneralConfig.PREVIEW_RESOLUTION.get().intValue();
    }

    static int textureSize(int pixels, int percent) {
        return Math.max(1, Math.round(pixels * percent / 100.0f));
    }

    public YsmPreviewRenderer(EntityRenderDispatcher entityRenderDispatcher) {
        this.entityRenderDispatcher = entityRenderDispatcher;
    }

    @Override
    public void prepare(YsmPreviewRenderState renderState, GuiRenderState guiRenderState,
                        net.minecraft.client.renderer.feature.FeatureRenderDispatcher featureRenderDispatcher,
                        int guiScale) {
        int percent = resolutionPercent();
        textureWidth = textureSize((renderState.x1() - renderState.x0()) * guiScale, percent);
        textureHeight = textureSize((renderState.y1() - renderState.y0()) * guiScale, percent);
        this.guiScale = guiScale * percent / 100.0f;
        originalState = renderState;
        try {
            // 仅替换离屏渲染尺寸；合成仍使用原始 GUI 区域、裁剪和变换。
            var target = percent == 100 ? renderState : new YsmPreviewRenderState(
                    renderState.renderState(), renderState.translation(), renderState.rotation(), renderState.overrideCameraAngle(),
                    0, 0, textureWidth, textureHeight, renderState.scale() * this.guiScale,
                    renderState.pose(), null, renderState.decor(), renderState.key());
            GeoBufferSource.withPreviewScratch(() -> super.prepare(target, guiRenderState, featureRenderDispatcher, percent == 100 ? guiScale : 1));
        } finally {
            originalState = null;
        }
    }

    // NeoForge 的池按原始像素尺寸查询；实际纹理按配置比例匹配。
    public boolean canBeReusedFor(YsmPreviewRenderState state, int width, int height) {
        return textureWidth == 0 || (textureWidth == textureSize(width, resolutionPercent())
                && textureHeight == textureSize(height, resolutionPercent()));
    }

    public boolean usedOnThisFrame() {
        return this.usedOnThisFrame;
    }

    public void resetUsedOnThisFrame() {
        this.usedOnThisFrame = false;
    }

    @Override
    public Class<YsmPreviewRenderState> getRenderStateClass() {
        return YsmPreviewRenderState.class;
    }

    @Override
    protected void renderToTexture(YsmPreviewRenderState renderState, PoseStack poseStack,
                                   SubmitNodeCollector submitNodeCollector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        Quaternionfc overriddenCameraAngle = renderState.overrideCameraAngle();
        CameraRenderState cameraRenderState = new CameraRenderState();
        if (overriddenCameraAngle != null) {
            cameraRenderState.orientation = overriddenCameraAngle.conjugate(new Quaternionf()).rotateY((float) Math.PI);
        }
        // 动画测试界面的装饰（床 / 草地 / 载具）先于模型提交，与 1.20.1 renderEntityPreview 的顺序一致
        // 床和草地使用自己的基座变换（不含模型姿态，如 sleep 的 Ry(yaw-90)）。
        YsmPreviewDecor decor = renderState.decor();
        if (decor != null) {
            poseStack.pushPose();
            Vector3fc decorTranslation = decor.translation();
            poseStack.translate(decorTranslation.x(), decorTranslation.y(), decorTranslation.z());
            poseStack.rotate(decor.rotation());
            renderDecor(decor, poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        Vector3fc translation = renderState.translation();
        poseStack.translate(translation.x(), translation.y(), translation.z());
        poseStack.rotate(renderState.rotation());
        // 旧版在施加角色的骑乘平移后才画载具，角色和座位共享同一个原点。
        if (decor != null && decor.vehicle() != null) {
            EntityRenderState vehicleState = this.entityRenderDispatcher.extractEntity(decor.vehicle(), 0.0f);
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, decor.yawDeg());
            this.entityRenderDispatcher.submit(vehicleState, cameraRenderState, 0.0, decor.vehicleY(), 0.0,
                    poseStack, submitNodeCollector);
            poseStack.popPose();
        }
        // 纸娃娃的 region 自动收紧：采集本次提交的实体顶点包围盒（纹理像素 → 绝对 GUI 像素），
        // 供下一帧 planRegion 使用。非纸娃娃 key 不采集（见 PipPreviewBounds#markAutoFit）。
        YsmPreviewRenderState source = originalState == null ? renderState : originalState;
        PipPreviewBounds.beginCapture(source.key(), source.x0(), source.y0(), this.guiScale, textureWidth, textureHeight);
        try {
            this.entityRenderDispatcher.submit(renderState.renderState(), cameraRenderState,
                    0.0, 0.0, 0.0, poseStack, submitNodeCollector);
        } finally {
            PipPreviewBounds.endCapture();
        }
    }

    /**
     * 1.20.1 {@code renderBedPreview} / {@code renderGroundPreview} 的 26.3 版。
     *
     * <p>两者的变换链都从"模型基座旋转之后"开始（1.20.1 里它们各自 new 一个 PoseStack，但渲染时
     * 仍会乘上当时的 model-view，故与模型共享同一坐标系与 depth 方向）：</p>
     * <ul>
     *   <li>床：{@code Ry(yaw + 180) · T(-0.5, 0, 0.5)}，之后提交床头和床尾；</li>
     *   <li>草地：{@code Ry(yaw) · T(-1.5, -1, -2.5)}，之后 3×3 草方块 + 草丛 + 郁金香按 1.20.1 的
     *       逐步 translate 排布；</li>
     * </ul>
     */
    private static void renderDecor(YsmPreviewDecor decor, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        float yaw = decor.yawDeg();
        if (decor.bed() != null) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, yaw + 180.0f);
            poseStack.translate(-0.5f, 0.0f, 0.5f);
            // 1.20.1 的床走物品用的 BedRenderer：床头朝南、床尾在原点以北一格。
            // 26.3+ 的床是两个方块模型，直接画默认状态只会得到半张床。
            BlockState bed = decor.bed().setValue(BedBlock.FACING, Direction.SOUTH);
            submitBlock(poseStack, submitNodeCollector, bed.setValue(BedBlock.PART, BedPart.HEAD));
            poseStack.translate(0.0f, 0.0f, -1.0f);
            submitBlock(poseStack, submitNodeCollector, bed.setValue(BedBlock.PART, BedPart.FOOT));
            poseStack.popPose();
        }
        if (decor.ground()) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, yaw);
            poseStack.translate(-1.5f, -1.0f, -2.5f);
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    poseStack.translate(0.0f, 0.0f, 1.0f);
                    submitBlock(poseStack, submitNodeCollector, Blocks.GRASS_BLOCK.defaultBlockState());
                }
                poseStack.translate(1.0f, 0.0f, -3.0f);
            }
            poseStack.translate(-1.0f, 1.0f, 1.0f);
            submitBlock(poseStack, submitNodeCollector, Blocks.SHORT_GRASS.defaultBlockState());
            poseStack.translate(0.0f, 0.0f, 1.0f);
            submitBlock(poseStack, submitNodeCollector, Blocks.RED_TULIP.defaultBlockState());
            poseStack.popPose();
        }
    }

    /**
     * 单个方块的提交：26.3 用 {@code BlockModelResolver} 提取 {@link BlockModelRenderState}
     * （= 1.20.1 的 {@code BlockRenderer#renderSingleBlock}），再交给 {@code submitBlockModel} 进管线。
     * 方块模型集随资源重载更新，而 {@code Minecraft#getModelManager()} 实例不变，故解析器可长期缓存。
     */
    private static void submitBlock(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, BlockState blockState) {
        BlockModelResolver resolver = blockModelResolver;
        if (resolver == null) {
            resolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
            blockModelResolver = resolver;
        }
        BlockModelRenderState blockRenderState = new BlockModelRenderState();
        resolver.update(blockRenderState, blockState, BlockDisplayContext.create());
        blockRenderState.submit(poseStack, submitNodeCollector, LIGHT_COORDS, OverlayTexture.NO_OVERLAY, 0);
    }

    /**
     * 与 vanilla {@code OversizedItemRenderer} 同款：blit 时标记本帧用过，
     * 供 {@link YsmPreviewRendererPool} 在帧末回收不再出现的预览（连同其纹理）。
     */
    @Override
    public void blitTexture(YsmPreviewRenderState renderState, GuiRenderState guiRenderState) {
        super.blitTexture(originalState == null ? renderState : originalState, guiRenderState);
        this.usedOnThisFrame = true;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "ysm_entity";
    }
}
