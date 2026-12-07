package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.client.bridge.RenderBridge;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.renderer.pip.PipPreviewBounds;
import com.elfmcys.yesstevemodel.client.renderer.pip.PipScissors;
import com.elfmcys.yesstevemodel.client.renderer.pip.YsmPreviewDecor;
import com.elfmcys.yesstevemodel.client.renderer.pip.YsmPreviewDecorSpec;
import com.elfmcys.yesstevemodel.client.renderer.pip.YsmPreviewRenderState;
import com.elfmcys.yesstevemodel.util.AnimatableCacheUtil;
import com.elfmcys.yesstevemodel.mixin.client.GuiGraphicsExtractorAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.joml.Matrix3x2f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.ExecutionException;

/**
 * 26.3 GUI 内 3D 实体预览。
 *
 * <p>26.3 的 GUI 走 GuiRenderState 提取体系：实体预览通过
 * {@link net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState}（Pictures-in-Picture）
 * 提交，由 {@code GuiEntityRenderer} 在独立纹理上渲染，自带裁剪与 ENTITY_IN_UI 光照，
 * 无需旧的 RenderSystem model-view / scissor / MultiBufferSource。</p>
 *
 * <p><b>⚠️ 不能用 vanilla {@code guiGraphics.entity(...)} 提交多个预览（2026.11.02 修复）</b>：
 * vanilla 的 {@code GuiRenderer} 对每个 PiP 状态类<b>只持有一个 renderer 实例与一份纹理</b>，
 * 同帧的多个 {@code GuiEntityRenderState} 会依次渲染进同一张纹理、blit 却都采样它 →
 * 全部显示"最后一个渲染的模型"（模型按钮网格互相覆盖、左侧大预览也被覆盖）。
 * 因此这里统一提交 {@link YsmPreviewRenderState}，由 {@code GuiRendererPreviewMixin} 交给
 * {@code YsmPreviewRendererPool} 按 key 池化的独立 renderer（一 key 一纹理），
 * 帧末回收未用到的预览。详见 {@code YsmPreviewRenderState} 类注释。</p>
 *
 * <p><b>关键点</b>：渲染状态必须经 {@link EntityRenderDispatcher#extractEntity} 提取
 * （而不是 {@code InventoryScreen} 内部直接 {@code createRenderState} 的路径），
 * 这样 {@code EntityRenderDispatcherMixin} 的 state→entity 映射才会被填充，
 * PiP 渲染时 {@code dispatcher.submit} 内的 YSM 接管（CustomPlayerRenderer / GeoBufferSource）
 * 才会生效 —— 否则 GUI 里永远只画原版皮肤。</p>
 *
 * <p>TODO port: YSM 自定义 Geo 模型目前经 GeoBufferSource → SubmitNodeCollector 提交，
 * 在 PiP 纹理上渲染；rip.ysm.gpu GPU 加速路径（原生 SIMD 顶点构建）仍排除中，
 * 待其按 renderpearl 重写后再评估接入。</p>
 */
public final class ModelPreviewRenderer {

    private static final int PREVIEW_VEHICLE_ID = -1000;

    /** 上一帧为动画预览临时设置的实体姿态（下一帧还原，见 renderAnimationPreview）。 */
    private static @Nullable LivingEntity PENDING_POSE_ENTITY;
    private static Pose PENDING_POSE_ORIGINAL;

    private static boolean previewMode = false;

    /**
     * 26.3 port: GUI 预览的模型朝向。1.20.1 在 renderEntityPreview/renderLivingEntityPreview 中
     * 直接改写预览实体的 yBodyRot/yRot/yHeadRot/xRot 再渲染（geo 渲染路径经
     * AnimatableEntity.processAnimationImpl → modelData.lerpBodyRot → setupRotations 消费实体字段，
     * 渲染状态上的 bodyRot 对 YSM geo 模型无效）。PiP 体系下提取与提交分处一帧的两端，
     * 这里按 UUID 暂存预览朝向，由 CustomPlayerRenderer#renderPlayer 在 submit 时同步改写/还原；
     * 仅对 DummyPlayer 预览实体生效（世界内永不渲染 DummyPlayer），故无需按帧清理。
     *
     * <p>数组语义 {@code {bodyRot, xRot, relHeadYaw}}（与 {@link #INVENTORY_PREVIEW_ROT} 前 3 位同源）：
     * 实体 yBodyRot = bodyRot、yRot = yHeadRot = bodyRot + relHeadYaw、xRot = xRot。
     * 全部传 {@code {stateBodyRot, 0, 0}}——1.20.1 {@code renderLivingEntityPreview}（模型按钮/
     * 材质格/模型设置界面/动画测试预览）把 yBodyRot/yRot/yHeadRot 都设为 previewYaw、xRot = 0，
     * 即头与身体同向、不随视线。（真实玩家预览——背包/主预览/纸娃娃——走
     * {@link #INVENTORY_PREVIEW_ROT}。）</p>
     */
    public static final java.util.concurrent.ConcurrentHashMap<java.util.UUID, float[]> PREVIEW_YAW =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 26.3 port: 真实玩家预览（背包 / PlayerModelScreen 主预览 / HUD·P 键纸娃娃）的朝向桥接。
     *
     * <p>1.20.1 的这些预览<b>直接改写预览实体</b>的 yBodyRot/yRot/yHeadRot/xRot（
     * {@code renderEntityInInventoryFollowsMouse}：yBodyRot=180+f·20、yRot=180+f·40、
     * xRot=-g·20；{@code renderPlayerOverlay} 则完全不改实体），geo 渲染路径自然吃到；
     * 26.3 vanilla 改的是 {@link LivingEntityRenderState} 的 bodyRot/yRot/xRot（YSM geo 路径读实体字段）。</p>
     *
     * <p>这些预览的实体是<b>真实 LocalPlayer</b>（同帧还会被世界渲染路径用另一个 state 渲染），
     * 故按<b>渲染状态对象</b>为键暂存（MapMaker weakKeys：状态随帧回收，条目无泄漏），
     * CustomPlayerRenderer#renderPlayer 在 submit 时命中该状态则同步改写实体旋转、渲染后还原并移除条目。</p>
     *
     * <p>数组语义 {@code {bodyRot, xRot, relHeadYaw, flagMode}}：实体
     * {@code yBodyRot = bodyRot}、{@code yRot/yHeadRot = bodyRot + relHeadYaw}、{@code xRot = xRot}；
     * {@code flagMode} 决定渲染期置哪个 RenderBridge 作用域标志（1.20.1 语义）：</p>
     * <ul>
     *   <li>{@code 0} = 不置；</li>
     *   <li>{@code 1} = preview（1.20.1 {@code InventoryScreenMixin} 在 vanilla
     *       {@code renderEntityInInventoryFollowsMouse} HEAD/RETURN 置 {@code setPreviewMode}
     *       ——背包预览与 PlayerModelScreen 主预览都走该 vanilla 函数）；</li>
     *   <li>{@code 2} = extraPlayer（HUD / P 键纸娃娃——1.20.1 {@code renderPlayerOverlay} 的
     *       {@code setExtraPlayerMode(true)}，该路径<b>不</b>置 previewMode）。</li>
     * </ul>
     *
     * <p>第 3 位（相对偏航）与 26.3 vanilla {@code LivingEntityRenderState.yRot} 语义一致
     * （{@code state.yRot = wrapDegrees(headRot - bodyRot)}）：背包/主预览传 {@code state.yRot}；
     * 纸娃娃的前三位是实体自身的<b>插值后真实值</b>（仅作记录）——1.20.1 renderPlayerOverlay
     * <b>完全不改实体</b>，故 {@code CustomPlayerRenderer} 对 {@code flagMode ≥ 2} 的条目
     * <b>不写实体字段</b>，该条目只作为 {@code RenderBridge.extraPlayer} 作用域标志的载体。</p>
     */
    public static final java.util.concurrent.ConcurrentMap<EntityRenderState, float[]> INVENTORY_PREVIEW_ROT =
            new com.google.common.collect.MapMaker().weakKeys().makeMap();

    /**
     * PlayerModelScreen 左侧主预览的 PiP 池 key。
     *
     * <p>该预览、HUD 纸娃娃、P 键纸娃娃用的都是<b>同一个真实 LocalPlayer</b>，不能拿实体当 key
     * （三个预览会共用一张纹理 → 又出现"互相覆盖"）。固定预览（模型按钮/材质格/设置界面）
     * 用的是各自独立的 {@link PlayerPreviewEntity}，直接以实体对象作 key 即可（见
     * {@link #submitFixed}）。</p>
     */
    public static final Object PIP_KEY_MAIN_PREVIEW = "ysm:pip:main_preview";

    /** HUD 纸娃娃的 PiP 池 key（与 {@link #PIP_KEY_MAIN_PREVIEW} 及 P 键界面区分）。 */
    public static final Object PIP_KEY_PAPERDOLL_HUD = "ysm:pip:paperdoll_hud";

    private ModelPreviewRenderer() {
    }

    public static void setPreviewMode(boolean mode) {
        previewMode = mode;
        RenderBridge.preview = mode;
    }

    public static boolean isPreviewMode() {
        return previewMode;
    }

    /**
     * 26.3 port: 由 {@code LevelRendererMixin} 在 level 渲染帧开始/结束时调用（语义同 1.20.1）。
     * 原实现写本地 {@code isFirstPersonMode} 标志，相关读取点已迁移到
     * {@link RenderBridge}，这里同时回写桥位：
     * {@code firstPerson}（CameraUtil/YSMBinding 等查询用）与
     * {@code firstPersonOnRenderThread}（AnimatableEntity#processAnimation 的 isFirstPerson 路径，
     * 决定渲染时消费 EntityRenderCache 的异步动画结果，动画时间线推进依赖它）。
     */
    public static void setFirstPersonMode(boolean mode) {
        RenderBridge.firstPerson = mode;
        RenderBridge.firstPersonOnRenderThread = mode;
    }

    public static boolean isFirstPerson() {
        return RenderBridge.firstPerson;
    }

    /**
     * 鼠标跟随预览（PlayerModelScreen 左侧主预览）。
     *
     * <p><b>与 1.20.1 逐值对照</b>（2026.09.26）：1.20.1 走原版
     * {@code InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y, size, relX, relY, entity)}
     * ——其内部为 {@code translate(x, y, 50) · scaling(size, size, -size) · Rz(180)·Rx}，
     * 即<b>模型脚底锚定在像素 (x, y)</b>、scale 为像素/块。YSM 1.20.1 调用点：
     * 区域 (guiLeft+5, guiTop+29)~(guiLeft+130, guiTop+200)、anchor (guiLeft+67, guiTop+190)、
     * size=70、鼠标跟随参考点 (guiLeft+67, guiTop+85)。</p>
     *
     * <p>26.3 PiP 语义换算：{@code GuiEntityRenderer.renderToTexture} 的完整变换为
     * {@code T(w/2, h/2) · S(s, s, -s) · T(translation) · R · v}（s = guiScale·scale；
     * {@code PictureInPictureRenderer.prepare} 先 translate(w/2, h/2)，其中
     * {@code getTranslateY(h, guiScale)} 返回<b>高度/2</b>——竖直锚点在区域顶下方
     * (y1-y0)/2 像素处（区域竖直中心）；
     * feet 在 Rz(180) 后映射到 translation.y，故 translation.y = (anchorY - 竖直锚点)/scale，
     * 正值向下）。yaw/pitch 用 1.20.1 的跟随参考点而非区域中心（1.20.1 原版函数直接收相对量）。</p>
     */
    public static void renderFollowsMouse(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                          float scale, float followCenterX, float followCenterY, float feetAnchorY,
                                          float mouseX, float mouseY,
                                          LivingEntity entity) {
        float yaw = (float) Math.atan((followCenterX - mouseX) / 40.0f);
        float pitch = (float) Math.atan((followCenterY - mouseY) / 40.0f);
        EntityRenderState state = extractState(entity, previewPartialTick());
        if (state == null) return;
        float stateBodyRot = 180.0f + yaw * 20.0f;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = stateBodyRot;
            living.yRot = yaw * 20.0f;
            if (living.pose != Pose.FALL_FLYING) {
                living.xRot = -pitch * 20.0f;
            } else {
                living.xRot = 0.0f;
            }
            normalizeScale(living);
            // 26.3 port: geo 渲染路径读实体旋转（见 INVENTORY_PREVIEW_ROT 注释），暂存预览朝向供
            // renderPlayer 使用。主预览传的是<b>真实 LocalPlayer</b>（不是 DummyPlayer，故不能走
            // PREVIEW_YAW），按 state 弱键登记——vanilla renderEntityInInventoryFollowsMouse 写的就是
            // 这三个量（bodyRot/yRot/xRot），flagMode = 1（1.20.1 InventoryScreenMixin 在 vanilla
            // renderEntityInInventoryFollowsMouse HEAD/RETURN 置 setPreviewMode(true)——主预览走的
            // 正是该 vanilla 函数，故 preview 作用域标志为 true）。
            // 头/视线对齐 1.20.1（2026.10.17）：相对头偏航 yRot = f·20、头俯仰 xRot = -g·20 必须落到
            // <b>实体</b>——geo 的头骨骼由 LivingAnimatable#applyHeadTracking 在渲染期按
            // modelData.headPitch(=-xRot)/netHeadYaw(=yHeadRot-yBodyRot) 驱动，模型的倾斜随鼠标。
            INVENTORY_PREVIEW_ROT.put(state, new float[]{stateBodyRot, living.xRot, yaw * 20.0f, 1.0f});
        }
        // 竖直锚点 = 区域竖直中心 y0 + (y1-y0)/2（PictureInPictureRenderer.prepare 的
        // getTranslateY(h, guiScale) 返回高度/2；此前误用宽度/2 导致模型整体下移
        // (h-w)/2 像素——相框错位 + 底部被裁的根因）
        Vector3f translation = new Vector3f(0.0f, (feetAnchorY - (y0 + (y1 - y0) / 2.0f)) / scale, 0.0f);
        Quaternionf rotationZ = new Quaternionf().rotateZ(Mth.PI);
        Quaternionf rotationX = new Quaternionf().rotateX(pitch * 20.0f * 0.017453292519943295f);
        rotationZ.mul(rotationX);
        // 26.3 vanilla（InventoryScreen.extractEntityInInventoryFollowsMouse）：override 只传
        // Rx(pitch)（GuiEntityRenderer 内部 conjugalte().rotateY(PI) 自补 Rz(180)），
        // 传合成 Rz·Rx 会使相机多转 180° 俯仰
        submit(guiGraphics, state, scale, translation, rotationZ, rotationX, x0, y0, x1, y1,
                PIP_KEY_MAIN_PREVIEW);
    }

    /**
     * 固定视角预览（模型/材质选择界面、模型按钮）。
     *
     * <p><b>与 1.20.1 逐值对照</b>（2026.09.26）：1.20.1 {@code renderLivingEntityPreview(x, y, scale, ...)}
     * 的模型视图变换为 {@code T(x, y, 1050) · S(1,1,-1) · T(0,0,1000) · S(scale) · Rz(180)·Rx(-10)}，
     * 即<b>模型脚底锚定在像素 (x, y)</b>、scale 为像素/块的<b>固定值</b>（无任何按 bbox 自适应），
     * 超出 scissor 的部分直接裁掉。</p>
     *
     * <p>26.3 PiP 换算：feet 经 Rz(180) 映射到 translation.y；PiP 竖直锚点在
     * {@code y0 + (y1-y0)/2}（vanilla getTranslateY 用高度/2）、水平锚点在区域中心。
     * 故 translation.x = (anchorX - 水平锚点)/scale、translation.y = (anchorY - 竖直锚点)/scale。
     * {@code bodyYawDeg}: 1.20.1 实体 yBodyRot=200 → 传 20（内部 state.bodyRot = 180+deg）；
     * disablePreviewRotation 时 1.20.1 额外 translate(0, 5.5, 1000)（旋转前的屏幕空间下移 5.5px），
     * 由调用点折入 anchorY。</p>
     *
     * @param cameraPitchDeg 相机俯仰角（度，1.20.1 预览惯用 -10；disablePreviewRotation 时 0）
     * @param bodyYawDeg     模型朝向（度，0 = 面向相机；1.20.1 预览惯用 20）
     * @param anchorX        模型脚底锚点 x（GUI 像素，1.20.1 renderLivingEntityPreview 的 x）
     * @param anchorY        模型脚底锚点 y（GUI 像素，1.20.1 renderLivingEntityPreview 的 y）
     */
    public static void renderFixed(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                   float scale, float cameraPitchDeg, float bodyYawDeg,
                                   float anchorX, float anchorY, LivingEntity entity) {
        submitFixed(guiGraphics, x0, y0, x1, y1, scale, cameraPitchDeg, bodyYawDeg, anchorX, anchorY,
                entity, previewPartialTick(), null, null, entity);
    }

    /**
     * {@link #renderFixed} 的 Animatable 重载：预览实体（PlayerPreviewEntity 等）是
     * LivingAnimatable 包装器，真正的 Entity 经 getEntity() 取出。
     */
    public static void renderFixed(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                   float scale, float cameraPitchDeg, float bodyYawDeg,
                                   float anchorX, float anchorY,
                                   com.elfmcys.yesstevemodel.client.entity.LivingAnimatable<?> animatable) {
        if (!(animatable.getEntity() instanceof LivingEntity previewEntity)) {
            return;
        }
        renderFixed(guiGraphics, x0, y0, x1, y1, scale, cameraPitchDeg, bodyYawDeg,
                anchorX, anchorY, previewEntity);
    }

    /**
     * 带姿态偏移的固定预览（ModernPlayerTextureScreen 动画测试）。
     *
     * <p><b>与 1.20.1 逐值对照</b>（2026.09.26）：1.20.1 {@code renderEntityPreview} 与
     * {@code renderPlayerForSettings} 同为 feet 锚定，但 poseStack 链为
     * {@code T(cx, cy) · S(1,1,-1) · T(0,0,1000) · S(zoom) · T(0, 0.8, 0) · Rz(180)·Rx(-10+pitch)}，
     * 其中 {@code T(0,0.8,0)} 位于 S(zoom) 与旋转之间（屏幕空间下移 0.8·zoom 像素）→ 折入 anchorY =
     * cy + 0.8·zoom。另有按当前动画的条件偏移/姿态（post-multiplied = 模型空间预旋转）：</p>
     * <ul>
     *   <li>sit: 模型空间 (0,-0.5,0)；ride: (0,0.85,0)；ride_pig: (0,0.3125,0)；boat: (0,-0.45,0)
     *       —— 预旋转偏移经 Rz(180)·Rx 折进 PiP translation；</li>
     *   <li>swim/swim_stand → Pose.SWIMMING；sneak/sneaking → Pose.CROUCHING（整帧保持姿态，见下）；</li>
     *   <li>sleep → Pose.SLEEPING + 模型空间 Ry(yaw-90) 预旋转 + (0.5,0.5625,0) 平移（1.20.1 逐值）；</li>
     *   <li>床 / 草地 / 载具（1.20.1 renderBedPreview / renderGroundPreview / renderVehicleForAnimation）
     *       → {@link YsmPreviewDecor}，由 {@code YsmPreviewRenderer} 在同一 PiP 纹理内提交。</li>
     * </ul>
     *
     * @param showGround 1.20.1 {@code renderEntityPreview} 的 renderGround 参数（草地平台开关）
     */
    public static void renderAnimationPreview(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                              float scale, float cameraPitchDeg, float bodyYawDeg,
                                              float anchorX, float anchorY,
                                              com.elfmcys.yesstevemodel.client.entity.LivingAnimatable<?> animatable,
                                              boolean showGround) {
        if (!(animatable.getEntity() instanceof LivingEntity previewEntity)) {
            return;
        }
        var animationTracker = ((com.elfmcys.yesstevemodel.client.entity.IPreviewAnimatable) animatable).getAnimationStateMachine();
        float modelYOffset = 0.0f;
        Pose poseOverride = null;
        if (animationTracker.isCurrentAnimation("sit")) {
            modelYOffset = -0.5f;
        } else if (animationTracker.isCurrentAnimation("ride")) {
            modelYOffset = 0.85f;
        } else if (animationTracker.isCurrentAnimation("ride_pig")) {
            modelYOffset = 0.3125f;
        } else if (animationTracker.isCurrentAnimation("boat")) {
            modelYOffset = -0.45f;
        }
        if (animationTracker.isCurrentAnimation("swim") || animationTracker.isCurrentAnimation("swim_stand")) {
            poseOverride = Pose.SWIMMING;
        } else if (animationTracker.isCurrentAnimation("sneak") || animationTracker.isCurrentAnimation("sneaking")) {
            poseOverride = Pose.CROUCHING;
        } else if (animationTracker.isCurrentAnimation("sleep")) {
            poseOverride = Pose.SLEEPING;
        }
        // 1.20.1 renderEntityPreview 的 sleep 分支：
        //   poseStack.mulPose(YP.rotationDegrees(yaw - 90)) / translate(0.5, 0.5625, 0)
        // 该 Ry 乘在 Rz(180)·Rx 之后（= 模型空间预旋转），平移也随该旋转 → 折进 extraRotation +
        // preRotationModelOffset，与 1.20.1 逐值等价。
        // 本方法的 bodyYawDeg 约定为 -yaw - 180（见 ModernPlayerTextureScreen 调用点），故还原
        // yaw = -bodyYawDeg - 180，sleep 旋转角 = yaw - 90。
        Quaternionf extraRotation = null;
        if (poseOverride == Pose.SLEEPING) {
            float sleepYawDeg = -bodyYawDeg - 180.0f - 90.0f;
            extraRotation = new Quaternionf().rotateY(sleepYawDeg * 0.017453292519943295f);
        }
        // 1.20.1 renderEntityPreview 的 yaw 参数（见上：bodyYawDeg = -yaw - 180）。
        float yawDeg = -bodyYawDeg - 180.0f;
        // 1.20.1 renderVehicleForAnimation：ride → 马、ride_pig → 猪、boat → 船
        EntityType<?> vehicleType = animationTracker.isCurrentAnimation("ride") ? EntityTypes.HORSE
                : animationTracker.isCurrentAnimation("ride_pig") ? EntityTypes.PIG
                : animationTracker.isCurrentAnimation("boat") ? EntityTypes.OAK_BOAT
                : null;
        Entity vehicle = createPreviewVehicle(vehicleType);
        float vehicleY = vehicle == null ? 0.0f : previewVehicleY(vehicle, previewEntity);
        YsmPreviewDecorSpec decor = new YsmPreviewDecorSpec(
                poseOverride == Pose.SLEEPING ? Blocks.BED.pick(DyeColor.RED).defaultBlockState() : null,
                // gui 是模型自己的界面预览动画，不叠加世界草地平台。
                showGround && !animationTracker.isCurrentAnimation("gui"), vehicle, vehicleY, yawDeg);
        Vector3f modelOffset = poseOverride == Pose.SLEEPING
                ? new Vector3f(0.5f, 0.5625f, 0.0f)
                : (modelYOffset == 0.0f ? null : new Vector3f(0.0f, modelYOffset, 0.0f));
        // 姿态（swim/sneak/sleep）必须在 PiP 真正渲染时仍生效：26.3 把"提取"与"geo 渲染"拆到一帧两端，
        // 而 geo 路径是在 PiP 阶段读实体字段/姿态的——若在这里 finally 立即还原，渲染时姿态已复原
        // （sleep 预览就不会躺下）。故与 1.20.1 同语义：整帧保持，下一次调用本方法时才还原上一帧的姿态。
        restorePendingPose();
        if (poseOverride != null) {
            PENDING_POSE_ENTITY = previewEntity;
            PENDING_POSE_ORIGINAL = previewEntity.getPose();
            previewEntity.setPose(poseOverride);
        }
        // 本路径只用于预览实体（DummyPlayer），无纸娃娃的姿态补偿 → 补偿角 0（与 submitFixed 内部一致）。
        submitFixed(guiGraphics, x0, y0, x1, y1, scale, cameraPitchDeg, bodyYawDeg, anchorX, anchorY,
                previewEntity, previewPartialTick(), modelOffset, extraRotation, previewEntity, decor);
    }

    /**
     * 关闭预览界面时显式还原临时姿态（供 {@code PlayerTextureScreen} / {@code ModernPlayerTextureScreen}
     * 的 {@code onClose} 调用）。
     *
     * <p>{@link #renderAnimationPreview} 的 swim/sneak/sleep 姿态是"整帧保持、下一次调用时还原"，
     * 若用户在该姿态下直接关掉界面，就再也不会有下一次调用 → 姿态会永久留在预览实体上
     * （目前实体是每次开界面新建的，所以看不出来；一旦复用预览实体就会把姿态带到别的预览里）。</p>
     */
    public static void clearPendingPose() {
        restorePendingPose();
    }

    /** 还原上一帧为预览临时设置的实体姿态（见 {@link #renderAnimationPreview} 的注释）。 */
    private static void restorePendingPose() {
        LivingEntity entity = PENDING_POSE_ENTITY;
        if (entity != null) {
            entity.setPose(PENDING_POSE_ORIGINAL);
            PENDING_POSE_ENTITY = null;
            PENDING_POSE_ORIGINAL = null;
        }
    }

    /**
     * 载具的竖直偏移：1.20.1 {@code renderVehicleEntity} 为
     * {@code -(vehicle.getPassengersRidingOffset() + rider.getMyRidingOffset())}。
     *
     * <p>26.3 删除了这两个方法（乘客位置改走 {@code EntityAttachments}），这里按 1.20.1 的实现取等价常量：
     * {@code getPassengersRidingOffset} = {@code bbHeight * 0.75}（{@code Entity} 默认；{@code Boat}
     * 覆写为 -0.1）、{@code getMyRidingOffset} = {@code Player} 的 -0.35（其余实体 0）。
     * 实测用 26.3 的 {@code getPassengerRidingPosition} 会偏大约 0.25 格（马半沉进草地平台）。</p>
     */
    private static float previewVehicleY(Entity vehicle, LivingEntity rider) {
        double seat = vehicle instanceof AbstractBoat ? -0.1 : vehicle.getBbHeight() * 0.75;
        double riderOffset = rider instanceof Player ? -0.35 : 0.0;
        return (float) (-seat - riderOffset);
    }

    /**
     * 1.20.1 {@code renderVehicleForAnimation} 的实体创建：经 {@link AnimatableCacheUtil#ENTITIES_CACHE}
     * 缓存（同 5 分钟过期），实体不加入世界、只用于 PiP 渲染。
     *
     * <p>26.3 差异：实体类型常量搬到 {@link EntityTypes}（{@code EntityType.PIG/HORSE/BOAT} → 消失），
     * 且 {@code EntityType#create} 需要 {@link EntitySpawnReason}（1.20.1 是 {@code create(Level)}）。</p>
     */
    private static @Nullable Entity createPreviewVehicle(@Nullable EntityType<?> type) {
        if (type == null) {
            return null;
        }
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        try {
            Entity vehicle = AnimatableCacheUtil.ENTITIES_CACHE.get(BuiltInRegistries.ENTITY_TYPE.getKey(type),
                    () -> type.create(level, EntitySpawnReason.EVENT));
            if (vehicle != null) {
                // 26.3：渲染状态提取会读 entity.getId()，未入世界的实体 ID 为 0（getId 会直接抛
                // "Tried to access entity ID before ID assignment"），故无条件赋一个预览专用 ID
                // （与 DummyPlayer 需要 setId 同源）。该实体不入世界，不与任何真实实体冲突。
                vehicle.setId(PREVIEW_VEHICLE_ID);
            }
            return vehicle;
        } catch (ExecutionException e) {
            return null;
        }
    }

    /**
     * HUD 纸娃娃 / 额外玩家渲染（1.20.1 renderPlayerOverlay 的 26.3 版）。
     *
     * <p><b>1.20.1 语义（务必逐值对照）</b>：1.20.1 <b>不修改实体</b>，而是把旋转直接乘到
     * PoseStack：模型视图 = {@code T(x + s·0.5, y + s·2.0) · S(1,1,-1) · S(scale) ·
     * Rz(180.1)·Ry(lerp(yBodyRotO,yBodyRot) + yawOffset - 180)}；而 geo 渲染路径的
     * {@code setupRotations} 会再乘一个 {@code Ry(180 - lerp(yBodyRotO,yBodyRot))}。两者相乘后
     * <b>玩家真实朝向被完全抵消</b>：净朝向 = {@code Rz(180.1)·Ry(yawOffset)} —— 即纸娃娃的朝向
     * 只由 {@code yawOffset} 决定，与玩家在世界里的朝向无关（这正是"offset"的含义）。</p>
     *
     * <p><b>26.3 PiP 换算</b>：PiP 阶段 {@code GuiEntityRenderer.renderToTexture} 会把
     * {@code GuiEntityRenderState.rotation()} 乘到 PoseStack 上（等价 1.20.1 的那次 PoseStack 旋转），
     * 故姿态补偿原样搬来：{@code rotation = Rz(180)·Ry(lerpBodyRot + yawOffset - 180)}，geo 再乘
     * {@code Ry(180 - lerpBodyRot)} → 净朝向 = {@code Rz(180)·Ry(yawOffset)}，与 1.20.1 逐值一致。
     * 实体字段<b>保持真实值</b>（1.20.1 也没改），故 molang/物理读到的朝向是真的。
     * 本方法传给 {@link #renderFixed} 的 {@code bodyYawDeg = -yawOffset}（因 stateBodyRot = 180 + deg，
     * 该 deg 约定来自"直接写实体字段"的旧实现），{@link #submitFixed} 内部再换算回
     * {@code yawOffset = -bodyYawDeg}。</p>
     *
     * <p>⚠️ 曾经移植错误（两轮）：① 误照"固定预览"做法取 {@code entity.yBodyRot = 真实bodyRot + yawOffset}，
     * 导致净朝向含 {@code -真实bodyRot}——纸娃娃随玩家世界朝向旋转、且 yawOffset 方向相反（已修）；
     * ② 为修正①而把补偿完全折进实体 {@code yBodyRot = 180 - yawOffset}（姿态 Ry 不再需要）——几何上
     * 与 1.20.1 等价，但实体字段被"污染"：模型包的按移动方向倾斜
     * （{@code ysm.input_horizontal}/{@code ysm.input_vertical} → {@code MathInterpolation} →
     * {@code entity.getViewYRot()}）与 {@code query.body_y_rotation}/{@code eye_target_y_rotation} 都读到
     * 假朝向 → 纸娃娃左右倾斜方向与 1.20.1 相反。现改回 1.20.1 的"实体不动、姿态补偿"结构。
     * 固定预览（ModelButton 等）不需要抵消，因为 1.20.1 的 {@code renderLivingEntityPreview} 本就
     * 直接改写实体 yBodyRot 且不加 PoseStack Ry，二者不可混淆。</p>
     *
     * <p>调用端 {@link com.elfmcys.yesstevemodel.client.renderer.ExtraPlayerOverlay}（HUD，fabric
     * HudElement）与 {@code ExtraPlayerRenderScreen}（P 键配置界面）均传
     * {@code yawOffset = PLAYER_YAW_OFFSET}。</p>
     *
     * <p><b>26.3 PiP region（= 渲染目标纹理 = 硬裁剪边界）——取整个 GUI 屏幕</b>：1.20.1 的纸娃娃
     * <b>完全无 scissor</b>（{@code renderPlayerOverlay} 直接把模型画进 GUI 的 model-view，
     * 模型可越界自由绘制），<b>唯一的裁剪来自屏幕边缘</b>（帧缓冲）。攻击/施法动画里伸出的武器、
     * 法阵等都会画到 {@code ExtraPlayerRenderScreen} 的红色配置框之外——1.20.1 照画不误。</p>
     *
     * <p>26.3 经 {@code guiGraphics.entity(...)} 提交，region 尺寸即独立 PiP 纹理尺寸，
     * 超出部分被直接丢弃（比 1.20.1 多出一层硬裁剪）。要把裁剪行为改回 1.20.1，region 就不能
     * 只按配置框加余量（攻击动画一超出就被切），而必须覆盖<b>整个 GUI 屏幕</b>——如此唯一的
     * 裁剪重新回到屏幕边缘，与 1.20.1 逐像素等价。region 变化不影响模型屏幕位置：PiP 的
     * translation 由模型脚底锚点与 region 中心折算（见 {@link #submitFixed}），换 region 只是
     * 换个更大的画布。</p>
     *
     * <p>代价：PiP 纹理 = 屏幕尺寸 × guiScale（颜色 + 深度各一份），且 HUD 纸娃娃每帧都要
     * 渲染/合成一次整屏尺寸的 quad。若将来需要收敛，可改为按模型几何包围盒（含当前动画）
     * 动态取 region——但那需要可信的模型 bbox，当前移植阶段以"行为与 1.20.1 一致"优先。</p>
     *
     * <p>模型脚底锚在 {@code (posX + 0.5·scale, posY + 2·scale)}，正是
     * {@code ExtraPlayerRenderScreen} 里那个红色配置框
     * {@code (posX, posY)-(posX + scale, posY + 2·scale)} 的底边中点（该框就是给用户调
     * 位置/大小的参照物）。</p>
     *
     * <p>⚠️ 曾经移植错误（两轮）：① region 取 {@code (posX ± scale, posY ± 2·scale)}——以框的
     * <b>左上角</b>为中心，right/bottom 边正好落在框线上（right = {@code posX + scale} = 框右边，
     * bottom = {@code posY + 2·scale} = 脚底），模型右半与脚底被切在红框上——用户报的
     * <b>"小人被边框截断"</b>；② 改成「配置框 + 四周各一个 scale 余量」后仍被切——攻击动画
     * 伸出的武器远超该余量。<b>教训：只要 region 有界就会裁掉动画里伸出去的几何，
     * 该界面在 1.20.1 本就无裁剪。</b></p>
     */
    public static void renderPlayerOverlay(GuiGraphicsExtractor guiGraphics, LocalPlayer player,
                                           float posX, float posY, float scale, float yawOffset,
                                           float zLevel, float partialTick, Object pipKey) {
        // region 自动收紧（2026.11.03）：1.20.1 无 scissor → 唯一裁剪是屏幕边缘，故 region 曾固定取整屏；
        // 现在按"上一帧实测的模型屏幕包围盒 ∪ 配置框 + 余量"规划（实测方法见 PipPreviewBounds），
        // 常见情况下纹理从整屏降到几倍配置框大小，动画伸出去时按 1.5 倍扩张、极端情况自然回到整屏。
        PipPreviewBounds.markAutoFit(pipKey);
        int guiWidth = guiGraphics.guiWidth();
        int guiHeight = guiGraphics.guiHeight();
        int[] region = PipPreviewBounds.planRegion(pipKey,
                posX, posY, posX + scale, posY + scale * 2.0f,
                scale, guiWidth, guiHeight);
        submitFixed(guiGraphics, region[0], region[1], region[2], region[3],
                scale, 0.0f, -yawOffset,
                posX + scale * 0.5f, posY + scale * 2.0f, player, partialTick, null, null, pipKey);
    }

    private static float previewPartialTick() {
        // 26.3/26.4 的 GUI 参数是帧间增量（getGameTimeDeltaTicks），不是当前刻内的插值进度。
        // 旧版预览从 Minecraft.getFrameTime() 取进度；动画控制器用 tickCount + 进度推进过渡。
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
    }

    /** 官方 26.1.2 模型卡片的取景；动画测试和材质格仍各用自己的参数。 */
    public static void renderModelCard(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                       boolean disableRotation, PlayerPreviewEntity preview) {
        if (!(preview.getEntity() instanceof LivingEntity entity)) return;
        EntityRenderState state = extractState(entity, previewPartialTick());
        if (!(state instanceof LivingEntityRenderState living)) return;
        living.bodyRot = 0.0f;
        living.yRot = 0.0f;
        // Geo 路径仍从实体取朝向。与官方一样把展示角放在 PiP 姿态里，不写成动画的视线输入。
        PREVIEW_YAW.put(entity.getUUID(), new float[]{0.0f, living.xRot, 0.0f});
        Quaternionf rotation = new Quaternionf().rotateZ(Mth.PI).rotateY(Mth.PI);
        if (!disableRotation) {
            rotation.rotateX(10.0f * Mth.DEG_TO_RAD).rotateY(-20.0f * Mth.DEG_TO_RAD);
        }
        submit(guiGraphics, state, 30.0f, new Vector3f(0.0f, disableRotation ? 1.2f : 1.0f, 0.0f),
                rotation, null, x0, y0, x1, y1, entity);
    }

    private static EntityRenderState extractState(LivingEntity entity, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null && minecraft.player == null) {
            return null;
        }
        return minecraft.getEntityRenderDispatcher().extractEntity(entity, partialTick);
    }

    private static void normalizeScale(LivingEntityRenderState living) {
        living.boundingBoxWidth /= living.scale;
        living.boundingBoxHeight /= living.scale;
        living.scale = 1.0f;
    }

    /** Rz(180)·Rx(cameraPitchDeg)·Ry(yawCompensationDeg)（1.20.1 预览的 rotationZ.mul(rotationX)，
     *  纸娃娃再补一层 pose Ry，见 {@link #submitFixed}）。 */
    private static Quaternionf fixedRotation(float cameraPitchDeg, float yawCompensationDeg) {
        Quaternionf rotationZ = new Quaternionf().rotateZ(Mth.PI);
        if (cameraPitchDeg != 0.0f) {
            rotationZ.mul(new Quaternionf().rotateX(cameraPitchDeg * 0.017453292519943295f));
        }
        if (yawCompensationDeg != 0.0f) {
            rotationZ.mul(new Quaternionf().rotateY(yawCompensationDeg * 0.017453292519943295f));
        }
        return rotationZ;
    }

    private static void submitFixed(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                    float scale, float cameraPitchDeg, float bodyYawDeg,
                                    float anchorX, float anchorY, LivingEntity entity, float partialTick,
                                    Vector3f preRotationModelOffset, Quaternionf extraRotation, Object pipKey) {
        submitFixed(guiGraphics, x0, y0, x1, y1, scale, cameraPitchDeg, bodyYawDeg, anchorX, anchorY, entity,
                partialTick, preRotationModelOffset, extraRotation, pipKey, null);
    }

    private static void submitFixed(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                    float scale, float cameraPitchDeg, float bodyYawDeg,
                                    float anchorX, float anchorY, LivingEntity entity, float partialTick,
                                    Vector3f preRotationModelOffset, Quaternionf extraRotation, Object pipKey,
                                    YsmPreviewDecorSpec decorData) {
        EntityRenderState state = extractState(entity, partialTick);
        if (state == null) return;
        float stateBodyRot = 180.0f + bodyYawDeg;
        // 26.3 port（2026.10.17，纸娃娃倾斜方向修正）：纸娃娃（renderPlayerOverlay 传入的真实
        // LocalPlayer）与"固定预览"（ModelButton/材质格/设置界面的 DummyPlayer）语义不同，必须分开：
        //
        //  * 固定预览：1.20.1 renderLivingEntityPreview 直接改写实体 yBodyRot/yRot/yHeadRot = previewYaw、
        //    xRot = 0（并同步渲染状态），端口照做。
        //  * 纸娃娃：1.20.1 renderPlayerOverlay **完全不改实体**，只在 PoseStack 上乘
        //    Rz(180.1)·Ry(lerp(yBodyRotO,yBodyRot) + yawOffset - 180)，geo 的 setupRotations 再乘
        //    Ry(180 - lerpBodyRot) → 净朝向只由 yawOffset 决定，而实体字段全程保持**真实值**。
        //
        // 端口此前把姿态补偿折进实体 yBodyRot（= 180 - yawOffset）——但实体的 yBodyRot/yHeadRot 同时
        // 是 molang 查询与物理的输入：模型包的"按移动方向倾斜"走
        // ysm.input_horizontal / ysm.input_vertical（MathInterpolation → entity.getViewYRot()），
        // 读到假朝向 → 纸娃娃的左右倾斜方向与 1.20.1 相反（与 z 无关的"前进/后退"分量在正面视角下
        // 几乎不可见，故用户只看到左右反）。现在与 1.20.1 完全同构：实体字段保持真实值，姿态补偿交给
        // PiP 的模型旋转（rotation = Rz(180)·Ry(lerpBodyRot + yawOffset - 180)，等价 1.20.1 的 PoseStack
        // 旋转；两者的 Ry 精确抵消，脚底在 v=0 故 translation/屏幕位置不变）。
        float yawCompensationDeg = 0.0f;
        Player paperdollPlayer = null;
        if (entity instanceof Player playerEntity && !PlayerPreviewEntity.isPreviewPlayer(playerEntity)) {
            paperdollPlayer = playerEntity;
        }
        if (state instanceof LivingEntityRenderState living && paperdollPlayer == null) {
            living.bodyRot = stateBodyRot;
            // 26.3 的 LivingEntityRenderState.yRot 是**相对头偏航**（
            // LivingEntityRenderer#extractRenderState：state.yRot = wrapDegrees(headRot - bodyRot)），
            // 而 1.20.1 renderLivingEntityPreview 把 yRot 与 yBodyRot 设成同一个 previewYaw →
            // 相对值恒为 0（头与身体同向、不随视线）。此处必须写 0，若写 bodyYawDeg（典型 20）会让
            // 原版回退渲染时头相对身体偏 20°（YSM 接管路径读 PREVIEW_YAW，故平时看不出来）。
            living.yRot = 0.0f;
            living.xRot = 0.0f;
            normalizeScale(living);
        }
        // 26.3 port: geo 渲染路径读实体旋转（见 PREVIEW_YAW 注释），暂存预览朝向供 renderPlayer 使用。
        // 1.20.1 renderLivingEntityPreview：yBodyRot = yRot = yHeadRot = previewYaw、xRot = 0
        // → 相对头偏航 0、头俯仰 0。
        if (entity instanceof Player previewPlayer && PlayerPreviewEntity.isPreviewPlayer(previewPlayer)) {
            PREVIEW_YAW.put(entity.getUUID(), new float[]{stateBodyRot, 0.0f, 0.0f});
        } else if (paperdollPlayer != null) {
            // 26.3 port (ExtraPlayerRenderScreen 右键拖拽旋转修复)：renderPlayerOverlay 传入的是
            // **真实 LocalPlayer**（HUD / 额外玩家渲染配置界面的纸娃娃），geo 路径只认实体字段，
            // 而真实玩家同帧还会被世界渲染路径用另一个 state 渲染——不能按 UUID 挂（会污染世界内
            // 旋转），复用 INVENTORY_PREVIEW_ROT 的 state 弱键语义：本 state 只在本次 PiP 提交中
            // 被 CustomPlayerRenderer#renderPlayer 消费（用后即 remove），世界渲染路径的 state 不命中。
            //
            // 1.20.1 的 renderPlayerOverlay 不改实体，故该条目只承载 extraPlayer 作用域标志
            // （flagMode = 2 → CustomPlayerRenderer 置 RenderBridge.extraPlayer：1.20.1
            // setExtraPlayerMode(true) → rendering_in_paperdoll / 纸娃娃专用物理管理器）；
            // 消费端见 flagMode ≥ 2 时**不写实体字段**。前三位传实体自己的插值值仅为记录。
            // 这样所有 molang 查询（body_y_rotation / eye_target_y_rotation / input_horizontal /
            // input_vertical / getYawSpeed）与物理都读到**真实**朝向，与 1.20.1 一致。
            float bodyRotInterp = Mth.rotLerp(partialTick, paperdollPlayer.yBodyRotO, paperdollPlayer.yBodyRot);
            float headRotInterp = Mth.rotLerp(partialTick, paperdollPlayer.yHeadRotO, paperdollPlayer.yHeadRot);
            float pitchInterp = Mth.lerp(partialTick, paperdollPlayer.xRotO, paperdollPlayer.getXRot());
            INVENTORY_PREVIEW_ROT.put(state, new float[]{
                    bodyRotInterp, pitchInterp, Mth.wrapDegrees(headRotInterp - bodyRotInterp), 2.0f});
            // 1.20.1 pose：Ry(lerpBodyRot + yawOffset - 180)；yawOffset = -bodyYawDeg（见 renderPlayerOverlay）。
            // 取插值后的 bodyRot（与 geo 的 modelData.lerpBodyRot 同式同 partialTick → 精确抵消）。
            yawCompensationDeg = bodyRotInterp - bodyYawDeg - 180.0f;
        }
        Quaternionf baseRotation = fixedRotation(cameraPitchDeg, yawCompensationDeg);
        Quaternionf rotation = new Quaternionf(baseRotation);
        if (extraRotation != null) {
            // 1.20.1 的模型空间预旋转（如 sleep 的 Ry(yaw-90)）：乘在 Rz(180)·Rx 之后，
            // 使下面的 preRotationModelOffset 也随之一同旋转。
            rotation.mul(extraRotation);
        }
        // 1.20.1 feet 锚定 → PiP translation：竖直锚点 = 区域竖直中心 y0 + (y1-y0)/2
        // （PictureInPictureRenderer.prepare 的 getTranslateY(h, guiScale) 返回<b>高度/2</b>；
        // 此前误用宽度/2 导致模型整体下移 (h-w)/2 像素——2D 相框错位 + 底部被裁的根因），
        // 水平锚点 = 区域中心；feet 经 Rz(180) 落在 translation.y，故按像素差 / scale 折算
        Vector3f anchorTranslation = new Vector3f(
                (anchorX - (x0 + x1) / 2.0f) / scale,
                (anchorY - (y0 + (y1 - y0) / 2.0f)) / scale,
                0.0f);
        Vector3f translation = new Vector3f(anchorTranslation);
        // 预旋转模型空间偏移（sit/ride 等）折进 translation：Δ = R · offset
        if (preRotationModelOffset != null) {
            translation.add(preRotationModelOffset.rotate(rotation));
        }
        // 床和草地各用自己的基座；载具在 PiP 中复用角色 pose，吃到 ride/boat 的姿态平移。
        YsmPreviewDecor decor = null;
        if (decorData != null) {
            decor = new YsmPreviewDecor(decorData, anchorTranslation, baseRotation);
        }
        // override 只传 Rx 部分（同 vanilla InventoryScreen 模式），rotation 含 Rz(180)
        // key：固定预览 / 动画预览由调用方传预览实体本身（每格独立）；纸娃娃（真实 LocalPlayer）由调用方
        // 传 PIP_KEY_* 常量（见 renderPlayerOverlay）——之前这里误传 entity，把纸娃娃的 key 也变成了
        // LocalPlayer 实体：HUD 与 P 键界面两个纸娃娃本会共用一张纹理（当前靠"P 键界面打开时 HUD 不画"
        // 才没暴露），且 PipPreviewBounds 的区域自适应也无法按键区分。
        submit(guiGraphics, state, scale, translation, rotation,
                new Quaternionf().rotateX(cameraPitchDeg * 0.017453292519943295f), x0, y0, x1, y1,
                pipKey, decor);
    }

    /**
     * 提交 YSM 自定义 PiP 预览状态（替代 vanilla {@code guiGraphics.entity(...)}）。
     *
     * <p>与 {@code GuiGraphicsExtractor#entity} 逐项等价：光照常量 {@code lightCoords = 15728880}
     * （0xF000F0）、scissor 取当前 scissorStack、区域/scale/translation/rotation 原样传递。
     * 差别只在状态类型（→ 池化渲染器，一 key 一纹理）与 {@code key}。</p>
     */
    private static void submit(GuiGraphicsExtractor guiGraphics, EntityRenderState state, float scale,
                               Vector3f translation, Quaternionf rotation, Quaternionf overrideCameraAngle,
                               int x0, int y0, int x1, int y1, Object key) {
        submit(guiGraphics, state, scale, translation, rotation, overrideCameraAngle, x0, y0, x1, y1, key, null);
    }

    /**
     * 带预览装饰（床 / 草地 / 载具）的提交，仅动画测试界面使用（见 {@link YsmPreviewDecor}）。
     */
    private static void submit(GuiGraphicsExtractor guiGraphics, EntityRenderState state, float scale,
                               Vector3f translation, Quaternionf rotation, Quaternionf overrideCameraAngle,
                               int x0, int y0, int x1, int y1, Object key, YsmPreviewDecor decor) {
        state.lightCoords = 15728880;
        GuiRenderState guiRenderState = ((GuiGraphicsExtractorAccessor) guiGraphics).ysm$getGuiRenderState();
        guiRenderState.addPicturesInPictureState(new YsmPreviewRenderState(state, translation, rotation,
                overrideCameraAngle, x0, y0, x1, y1, scale, new Matrix3x2f(guiGraphics.pose()),
                PipScissors.peek(guiGraphics), decor, key));
    }
}
