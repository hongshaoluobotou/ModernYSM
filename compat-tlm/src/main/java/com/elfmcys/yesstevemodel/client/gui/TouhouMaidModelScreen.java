package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.ClientModelManager;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.Optional;

/** 女仆模型选择界面，预览和按钮操作均绑定到当前女仆。 */
public class TouhouMaidModelScreen extends PlayerModelScreen {

    private final EntityMaid maid;

    public TouhouMaidModelScreen(EntityMaid maid) {
        this.maid = maid;
    }

    @Override
    public ModelButton createModelButton(int x, int y, boolean isAuthLocked, PlayerPreviewEntity previewEntity,
                                         ModelAssembly modelAssembly, String targetModelId) {
        return new TouhouMaidModelButton(x, y, isAuthLocked, previewEntity, modelAssembly, this.maid, targetModelId);
    }

    /** 只在女仆当前模型 ID 对应的装配就绪后打开贴图页，惰性加载期间留在模型页。 */
    @Override
    protected void openTextureScreen() {
        MaidCapabilityClientStore.get(this.maid).ifPresent(cap -> {
            String modelId = cap.getModelId();
            ClientModelManager.getModelContext(modelId).ifPresent(assembly ->
                    Minecraft.getInstance().setScreenAndShow(new TouhouMaidTextureScreen(this, modelId, assembly, this.maid)));
        });
    }

    @Override
    protected Optional<ModelAssembly> findCurrentModelAssemblyForInfo() {
        return MaidCapabilityClientStore.get(this.maid).flatMap(cap -> ClientModelManager.getModelContext(cap.getModelId()));
    }

    @Override
    public ModelInfoScreen createModelInfoScreen(PlayerModelScreen parentScreen, ModelAssembly modelAssembly) {
        return new ModelInfoScreen(parentScreen, modelAssembly);
    }

    @Override
    public void renderModelPreview(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.enableScissor(this.guiLeft + 5, this.guiTop + 29, this.guiLeft + 130, this.guiTop + 200);
        ModelPreviewRenderer.renderFollowsMouse(guiGraphics,
                this.guiLeft + 5, this.guiTop + 29, this.guiLeft + 130, this.guiTop + 200,
                70.0f, this.guiLeft + 67, this.guiTop + 85, this.guiTop + 190,
                mouseX, mouseY, this.maid);
        guiGraphics.disableScissor();
        MaidCapabilityClientStore.get(this.maid).ifPresent(cap -> {
            List<FormattedCharSequence> lines = this.font.split(FormattedText.of(
                    ClientModelManager.getModelContext(cap.getModelId()).map(context -> {
                        Metadata metadata = context.getModelData().getExtraInfo();
                        if (metadata != null) {
                            return ModelMetadataPresenter.getLocalizedModelString(context, "metadata.name", metadata.getName());
                        }
                        return StringPool.EMPTY;
                    }).filter(name -> StringUtils.isNoneBlank(name))
                            .orElse(FileTypeUtil.getNameWithoutArchiveExtension(cap.getModelId()))), 125);
            int lineY = this.guiTop + 205;
            for (FormattedCharSequence line : lines) {
                guiGraphics.text(this.font, line, this.guiLeft + ((135 - this.font.width(line)) / 2), lineY, 15986656);
                lineY += 10;
            }
        });
    }
}
