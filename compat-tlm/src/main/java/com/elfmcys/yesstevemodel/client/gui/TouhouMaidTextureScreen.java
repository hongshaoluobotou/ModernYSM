package com.elfmcys.yesstevemodel.client.gui;

import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.gui.button.TextureButton;
import com.elfmcys.yesstevemodel.client.gui.button.TouhouMaidTextureButton;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

/** 女仆贴图选择界面。格子和中央预览均使用女仆的模型与贴图。 */
public class TouhouMaidTextureScreen extends PlayerTextureScreen {

    private final EntityMaid maid;

    public TouhouMaidTextureScreen(PlayerModelScreen parentScreen, String modelId, ModelAssembly modelAssembly, EntityMaid maid) {
        super(parentScreen, modelId, modelAssembly);
        this.maid = maid;
    }

    @Override
    protected void syncPreviewModelAndTexture(String modelId) {
        this.modelHolder.initModelWithTexture(modelId, this.maid.getYsmModelTexture());
    }

    @Override
    public TextureButton createTextureButton(int x, int y, PlayerPreviewEntity previewEntity, int textureIndex) {
        return new TouhouMaidTextureButton(x, y, previewEntity, this.maid, textureIndex, this.renderContext);
    }
}
