package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.ClientModelManager;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapability;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.gui.button.ModelButton;
import com.elfmcys.yesstevemodel.client.gui.button.TouhouMaidModelButton;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.client.renderer.ModelPreviewRenderer;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.resource.models.Metadata;
import com.elfmcys.yesstevemodel.util.FileTypeUtil;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 女仆专用模型选择界面（1.20.1 Forge → 26.3 Fabric 移植）。
 *
 * <p>26.3 适配点：
 * <ul>
 *   <li>提取式 GUI：绘制从 {@code render} 迁到 {@link #renderModelPreview(GuiGraphicsExtractor, int, int, float)}，
 *       绘制目标为 {@code GuiGraphicsExtractor}（非旧版 {@code GuiGraphics}），文字用
 *       {@code guiGraphics.text(...)} 替代旧版 {@code drawString}。</li>
 *   <li>PiP 预览：旧版 {@code InventoryScreen.renderEntityInInventoryFollowsMouse} + {@code RenderSystem.enableScissor}
 *       已不存在，改走 {@link ModelPreviewRenderer#renderFollowsMouse}，裁剪区改为像素坐标的
 *       {@code guiGraphics.enableScissor(x0,y0,x1,y1)}。</li>
 *   <li>capability 替代：1.20.1 的 Forge Capability（{@code MaidCapabilityProvider.MAID_CAP}）改为
 *       {@link MaidCapabilityClientStore#get(EntityMaid)} 的客户端侧存储。</li>
 * </ul>
 */
public class TouhouMaidModelScreen extends PlayerModelScreen {

    private final EntityMaid maid;

    public TouhouMaidModelScreen(EntityMaid maid) {
        this.maid = maid;
    }

    /**
     * 覆盖工厂：让每个模型格子用女仆版按钮，点击后写 capability 并发 TLM 网络包。
     * 26.3 基类为 6 参签名（末参 targetModelId），与 1.20.1 一致。
     */
    @Override
    public ModelButton createModelButton(int x, int y, boolean isAuthLocked, PlayerPreviewEntity previewEntity, ModelAssembly modelAssembly, String targetModelId) {
        return new TouhouMaidModelButton(x, y, isAuthLocked, previewEntity, modelAssembly, this.maid, targetModelId);
    }

    /**
     * 覆盖工厂：进入贴图界面时优先使用女仆当前 YSM 模型的 assembly。
     * capability 缺失时回退到基类传入的 assembly（26.3 基类返回 {@code Screen}，非旧版 PlayerTextureScreen）。
     */
    @Override
    public Screen createTextureScreen(PlayerModelScreen other, String str, ModelAssembly modelAssembly) {
        ModelAssembly currentAssembly = MaidCapabilityClientStore.get(this.maid)
                .map(MaidCapability::getModelAssembly)
                .orElse(null);
        return new TouhouMaidTextureScreen(other, str, Objects.requireNonNullElse(currentAssembly, modelAssembly), this.maid);
    }

    /**
     * 覆盖工厂：模型信息界面同样使用女仆当前 YSM 模型的 assembly。
     * 26.3 的 {@link ModelInfoScreen} 只有 {@code (PlayerModelScreen, ModelAssembly)} 两参构造。
     */
    @Override
    public ModelInfoScreen createModelInfoScreen(PlayerModelScreen other, ModelAssembly modelAssembly) {
        ModelAssembly currentAssembly = MaidCapabilityClientStore.get(this.maid)
                .map(MaidCapability::getModelAssembly)
                .orElse(null);
        return new ModelInfoScreen(other, Objects.requireNonNullElse(currentAssembly, modelAssembly));
    }

    /**
     * 绘制左侧女仆预览与模型名。
     * 26.3 适配：PiP 预览 + 提取式 GUI（见类注释）；模型名仍按 1.20.1 的 125px 折行、
     * 起始 y = guiTop+205、行距 10、颜色 15986656 绘制，仅把 drawString 换成 guiGraphics.text。
     */
    @Override
    public void renderModelPreview(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.enableScissor(this.guiLeft + 5, this.guiTop + 29, this.guiLeft + 130, this.guiTop + 200);
        ModelPreviewRenderer.renderFollowsMouse(guiGraphics,
                this.guiLeft + 5, this.guiTop + 29, this.guiLeft + 130, this.guiTop + 200,
                70.0f, this.guiLeft + 67, this.guiTop + 85, this.guiTop + 190,
                mouseX, mouseY, this.maid, partialTick);
        guiGraphics.disableScissor();
        MaidCapabilityClientStore.get(this.maid).ifPresent(cap -> {
            List<FormattedCharSequence> listSplit = this.font.split(FormattedText.of(ClientModelManager.getModelContext(cap.getModelId()).map(it -> {
                Metadata metadata = it.getModelData().getExtraInfo();
                if (metadata != null) {
                    return ModelMetadataPresenter.getLocalizedModelString(it, "metadata.name", metadata.getName());
                }
                return StringPool.EMPTY;
            }).filter(charSequence -> StringUtils.isNoneBlank(charSequence))
                    .orElse(FileTypeUtil.getNameWithoutArchiveExtension(cap.getModelId()))), 125);
            int lineY = this.guiTop + 205;
            for (FormattedCharSequence formattedCharSequence : listSplit) {
                // 26.3：1.20.1 的 guiGraphics.drawString → guiGraphics.text(Font, ..., x, y, color)
                guiGraphics.text(this.font, formattedCharSequence, this.guiLeft + ((135 - this.font.width(formattedCharSequence)) / 2), lineY, 15986656);
                lineY += 10;
            }
        });
    }
}
