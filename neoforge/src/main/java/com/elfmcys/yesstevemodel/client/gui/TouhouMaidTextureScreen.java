package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.gui.button.TextureButton;
import com.elfmcys.yesstevemodel.client.gui.button.TouhouMaidTextureButton;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

/**
 * 女仆专用贴图选择界面（1.20.1 Forge → 26.3 Fabric 移植）。
 *
 * <p>26.3 适配点：
 * <ul>
 *   <li>不再覆写 {@code renderTexturePreview}：26.3 基类 {@link PlayerTextureScreen#renderTexturePreview}
 *       已按 {@code this.modelId} 正确预览（PiP + 提取式 GUI），1.20.1 用的
 *       {@code ModelPreviewRenderer.renderEntityPreview} / {@code RenderSystem.enableScissor(scissorX, ...)}
 *       在 26.3 已不存在，照抄反而会画错实体。</li>
 *   <li>只需覆写贴图按钮工厂，换成女仆版按钮（写 capability + 发 TLM 26.3 网络包）。</li>
 * </ul>
 */
public class TouhouMaidTextureScreen extends PlayerTextureScreen {

    private final EntityMaid maid;

    public TouhouMaidTextureScreen(PlayerModelScreen modelScreen, String str, ModelAssembly modelAssembly, EntityMaid maid) {
        super(modelScreen, str, modelAssembly);
        this.maid = maid;
    }

    /** 覆盖工厂：贴图格子用女仆版按钮；renderContext 是基类 public 字段，即本屏 assembly。 */
    @Override
    public TextureButton createTextureButton(int x, int y, PlayerPreviewEntity previewEntity, int textureIndex) {
        return new TouhouMaidTextureButton(x, y, previewEntity, this.maid, textureIndex, this.renderContext);
    }
}
