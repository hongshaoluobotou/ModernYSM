package com.elfmcys.yesstevemodel.client.gui.button;

import com.elfmcys.yesstevemodel.client.gui.YsmGuiPipelines;
import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.capability.StarModelsCapability;
import com.elfmcys.yesstevemodel.client.ClientModelManager;
import com.elfmcys.yesstevemodel.client.ClientOnlyMode;
import com.elfmcys.yesstevemodel.client.ClientOnlySelection;
import com.elfmcys.yesstevemodel.client.animation.AnimationTracker;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.gui.ModelMetadataPresenter;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.client.model.PlayerModelBundle;
import com.elfmcys.yesstevemodel.client.renderer.ModelPreviewRenderer;
import com.elfmcys.yesstevemodel.client.renderer.RendererManager;
import com.elfmcys.yesstevemodel.client.upload.IResourceLocatable;
import com.elfmcys.yesstevemodel.client.upload.UploadManager;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.Animation;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import com.elfmcys.yesstevemodel.network.message.C2SRequestSwitchModelPacket;
import com.elfmcys.yesstevemodel.resource.models.Metadata;
import com.elfmcys.yesstevemodel.util.FileTypeUtil;
import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMaps;
import net.minecraft.util.Util;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;
import rip.ysm.gpu.Pie;

import java.util.List;
import java.util.Objects;

public class ModelButton extends Button {

    private static final Identifier ICON_TEXTURE = Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "texture/icon.png");

    public final boolean isStarred;

    private final int backgroundColor;

    public final ModelAssembly renderContext;

    public final PlayerPreviewEntity modelIdHolder;

    private final String modelId;

    private final String modelName;

    private final String authorName;

    private final double animationDuration;

    private final boolean disablePreviewRotation;

    private final Component displayName;

    private final String targetModelId;

    @Nullable
    private IResourceLocatable backgroundTexture;

    @Nullable
    private IResourceLocatable foregroundTexture;

    @Nullable
    private String cachedLanguage;

    @Nullable
    private List<Component> tooltipLines;

    @Nullable
    private List<Component> detailedTooltipLines;

    private long lastHoverTime;

    public ModelButton(int x, int y, boolean isAuthLocked, PlayerPreviewEntity playerPreviewEntity, ModelAssembly textureRegistry) {
        this(x, y, isAuthLocked, playerPreviewEntity, textureRegistry, playerPreviewEntity.getModelId());
    }

    public ModelButton(int x, int y, boolean isAuthLocked, PlayerPreviewEntity playerPreviewEntity, ModelAssembly textureRegistry, String targetModelId) {
        super(x, y, 52, 90, createDisplayName(playerPreviewEntity, textureRegistry), button -> {
        }, DEFAULT_NARRATION);
        this.targetModelId = targetModelId;
        this.backgroundTexture = null;
        this.foregroundTexture = null;
        this.tooltipLines = null;
        this.detailedTooltipLines = null;
        this.lastHoverTime = -1L;
        this.isStarred = isAuthLocked;
        this.backgroundColor = isAuthLocked ? 2130706432 : -12369342;
        this.renderContext = textureRegistry;
        this.modelIdHolder = playerPreviewEntity;
        this.modelIdHolder.markModelCard();
        this.disablePreviewRotation = textureRegistry.getModelData().getModelProperties().isDisablePreviewRotation();
        this.displayName = Component.literal(FileTypeUtil.getNameWithoutArchiveExtension(playerPreviewEntity.getModelId()));
        this.backgroundTexture = textureRegistry.getTextureRegistry().getGuiBackground() == null ? null : UploadManager.getOrCreateLocatableWithSize(textureRegistry.getTextureRegistry().getGuiBackground(), true, 200);
        this.foregroundTexture = textureRegistry.getTextureRegistry().getGuiForeground() == null ? null : UploadManager.getOrCreateLocatableWithSize(textureRegistry.getTextureRegistry().getGuiForeground(), true, 200);
        PlayerModelBundle animationBundle = ClientModelManager.isModelPending(this.targetModelId) ? null : textureRegistry.getAnimationBundle();
        Object2ReferenceMap<String, Animation> bundles = animationBundle == null ? Object2ReferenceMaps.emptyMap() : animationBundle.getMainAnimations();
        if (bundles.containsKey("hover")) {
            this.modelId = "hover";
        } else {
            this.modelId = "empty";
        }
        if (bundles.containsKey("hover_fadeout")) {
            this.modelName = "hover_fadeout";
            this.animationDuration = bundles.get("hover_fadeout").animationLength * 50.0f;
        } else {
            this.modelName = "empty";
            this.animationDuration = 0.0d;
        }
        if (bundles.containsKey("focus")) {
            this.authorName = "focus";
        } else {
            this.authorName = "empty";
        }
    }

    private static MutableComponent createDisplayName(PlayerPreviewEntity previewEntity, ModelAssembly modelAssembly) {
        Metadata metadata2 = modelAssembly.getModelData().getExtraInfo();
        if (metadata2 == null || StringUtils.isBlank(metadata2.getName())) {
            return Component.literal(FileTypeUtil.getNameWithoutArchiveExtension(previewEntity.getModelId()));
        }
        return Component.literal(ModelMetadataPresenter.getLocalizedModelString(modelAssembly, "metadata.name", metadata2.getName()));
    }

    public Component getMessage() {
        if (GeneralConfig.SHOW_MODEL_ID_FIRST.get().booleanValue()) {
            return this.displayName;
        }
        return super.getMessage();
    }

    public void onPress(InputWithModifiers input) {
        LocalPlayer localPlayer;
        if (ClientModelManager.isModelPending(this.targetModelId)) {
            return;
        }
        if (!this.isStarred && (localPlayer = Minecraft.getInstance().player) != null) {
            PlayerCapability.get(localPlayer).ifPresent(cap -> {
                if (NetworkHandler.isClientConnected() && !ClientOnlyMode.isForced()) {
                    if (cap.hasMolangVars(this.modelIdHolder.getModelAssembly().getModelData().getHashId())) {
                        cap.initModelWithTexture(this.modelIdHolder.getModelId(), this.modelIdHolder.getCurrentTextureName());
                        NetworkHandler.sendToServer(new C2SRequestSwitchModelPacket(cap.getModelId(), cap.getCurrentTextureName()));
                        return;
                    } else {
                        NetworkHandler.sendToServer(new C2SRequestSwitchModelPacket(this.modelIdHolder.getModelId(), this.modelIdHolder.getCurrentTextureName()));
                        return;
                    }
                }
                cap.initModelWithTexture(this.modelIdHolder.getModelId(), this.modelIdHolder.getCurrentTextureName());
                ClientOnlySelection.save(this.modelIdHolder.getModelId(), this.modelIdHolder.getCurrentTextureName());
            });
        }
    }

    //#if MC>=260400
    public void extractContents(GuiGraphicsExtractor guiGraphics) {
        int mouseX = guiGraphics.mouseX();
        int mouseY = guiGraphics.mouseY();
        float partialTick = guiGraphics.partialTicks();
    //#else
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
    //#endif
        AnimationTracker c0117x8455a741Mo1262xaffeef43 = this.modelIdHolder.getAnimationStateMachine();
        if (isHovered()) {
            this.lastHoverTime = Util.getMillis();
            c0117x8455a741Mo1262xaffeef43.setPreviousAnimation(this.modelId);
        } else if (Util.getMillis() - this.lastHoverTime < this.animationDuration) {
            c0117x8455a741Mo1262xaffeef43.setPreviousAnimation(this.modelName);
        } else {
            c0117x8455a741Mo1262xaffeef43.setPreviousAnimation("empty");
        }
        if (isFocused()) {
            c0117x8455a741Mo1262xaffeef43.setQueuedAnimation(this.authorName);
        } else {
            c0117x8455a741Mo1262xaffeef43.setQueuedAnimation("empty");
        }
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int x = getX();
        int y = getY();
        guiGraphics.fillGradient(x, y, x + this.width, y + this.height, this.backgroundColor, this.backgroundColor);
        if (this.backgroundTexture != null) {
            guiGraphics.blit(YsmGuiPipelines.TEXTURED, this.backgroundTexture.getIdentifier().get(), x, y, 0.0f, 0.0f, this.width, this.height, this.width, this.height);
        }
        if (ClientModelManager.isModelPending(this.targetModelId)) {
            drawLoading(guiGraphics, x + (this.width / 2.0f), y + ((this.height - 20) / 2.0f), 8.0f);
        } else {
            // 26.3 port: 经 ModelPreviewRenderer.renderFixed 走 GuiEntityRenderState(PiP) 体系恢复 3D 模型预览。
            // 与 1.20.1 逐值对照：scissor (x, y, 52, 70)；renderLivingEntityPreview(x + 26, y + 45 + 20, 30, ...)，
            // feet 锚定 y+65；disablePreviewRotation 时 1.20.1 额外 translate(0, 5.5) → y+70.5。
            // 不需要 enableScissor：PiP 的 region 参数就是渲染目标纹理 = 硬裁剪边界，
            // 这里传入的 region 与 1.20.1 的 scissor 完全一致（多包一层 scissor 会让两处必须同步修改）。
            ModelPreviewRenderer.renderFixed(guiGraphics, x, y, x + this.width, y + this.height - 20,
                    30.0f, this.disablePreviewRotation ? 0.0f : -10.0f,
                    this.disablePreviewRotation ? 0.0f : 20.0f,
                    x + this.width / 2.0f,
                    y + this.height / 2.0f + 20.0f + (this.disablePreviewRotation ? 5.5f : 0.0f),
                    this.modelIdHolder);
        }
        int starZ = 3500;
        if (this.foregroundTexture != null) {
            guiGraphics.blit(YsmGuiPipelines.TEXTURED, this.foregroundTexture.getIdentifier().get(), x, y, 0.0f, 0.0f, this.width, this.height, this.width, this.height);
        }
        List listSplit = font.split(getMessage(), 45);
        if (listSplit.size() > 1) {
            guiGraphics.centeredText(font, (FormattedCharSequence) listSplit.get(0), x + (this.width / 2), (y + this.height) - 19, 15986656);
            guiGraphics.centeredText(font, (FormattedCharSequence) listSplit.get(1), x + (this.width / 2), (y + this.height) - 10, 15986656);
        } else {
            guiGraphics.centeredText(font, getMessage(), x + (this.width / 2), (y + this.height) - 15, 15986656);
        }
        if (!this.isStarred && (isHovered() || isFocused())) {
            guiGraphics.fill(x, y + 1, x + 1, (y + this.height) - 1, -790560);
            guiGraphics.fill(x, y, x + this.width, y + 1, -790560);
            guiGraphics.fill((x + this.width) - 1, y + 1, x + this.width, (y + this.height) - 1, -790560);
            guiGraphics.fill(x, (y + this.height) - 1, x + this.width, y + this.height, -790560);
        }
        if (this.isStarred) {
            guiGraphics.fill(x, y, x + this.width, y + this.height, -1625152990);
        }
        if (minecraft.player != null) {
            StarModelsCapability.get(minecraft.player).ifPresent(cap -> {
                if (cap.containsModel(this.modelIdHolder.getModelId())) {
                    guiGraphics.blit(YsmGuiPipelines.TEXTURED, ICON_TEXTURE, (x + this.width) - 14, y, 16.0f, 0.0f, 16, 16, 256, 256);
                }
            });
        }
    }

    public static void drawLoading(GuiGraphicsExtractor guiGraphics, float centerX, float centerY, float radius) {
        float thickness = Math.max(1.5f, radius * 0.28f);
        float inner = radius - thickness;
        float time = (System.nanoTime() % 10_000_000_000L) / 1.0E9f;

        Pie.draw(guiGraphics, centerX, centerY, inner, radius, 0.0f, Pie.tau, 0x33FFFFFF);

        float sweepPhase = (time % 2.0f) / 2.0f;
        float eased = 0.5f - 0.5f * Mth.cos(sweepPhase * Pie.tau);
        float sweep = Mth.lerp(eased, 0.12f, 0.78f) * Pie.tau;
        float start = ((time % 1.4f) / 1.4f) * Pie.tau + sweepPhase * Pie.tau;

        Pie.draw(guiGraphics, centerX, centerY, inner, radius, start, start + sweep, 0xFFF3D08A);
    }

    public void renderTooltip(GuiGraphicsExtractor guiGraphics, Screen screen, int mouseX, int mouseY) {
        if (isHovered()) {
            guiGraphics.pose().pushMatrix();
            guiGraphics.pose().translate(0.0f, 0.0f);
            String selected = Minecraft.getInstance().getLanguageManager().getSelected();
            if (!Objects.equals(this.cachedLanguage, selected)) {
                this.cachedLanguage = selected;
                this.detailedTooltipLines = null;
                this.tooltipLines = null;
            }
                // 26.3 port（SDL）：1.20.1 为 GLFW 键码 340/344（左/右 Shift）；26.3 isKeyDown 按
            // SDL scancode 索引键盘状态缓冲，Shift 的 scancode 是 225/229（InputConstants.KEY_LSHIFT/KEY_RSHIFT）。
            if (InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)) {
                if (this.detailedTooltipLines == null) {
                    this.detailedTooltipLines = ModelMetadataPresenter.buildModelTooltip(this.renderContext, selected, this.modelIdHolder.getModelId(), true);
                }
                guiGraphics.setComponentTooltipForNextFrame(Minecraft.getInstance().font, this.detailedTooltipLines, mouseX, mouseY);
            } else {
                if (this.tooltipLines == null) {
                    this.tooltipLines = ModelMetadataPresenter.buildModelTooltip(this.renderContext, selected, this.modelIdHolder.getModelId(), false);
                }
                guiGraphics.setComponentTooltipForNextFrame(Minecraft.getInstance().font, this.tooltipLines, mouseX, mouseY);
            }
            guiGraphics.pose().popMatrix();
        }
    }

    public boolean clicked(double mouseX, double mouseY) {
        return !this.isStarred && this.isMouseOver(mouseX, mouseY);
    }
}
