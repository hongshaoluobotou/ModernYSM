package com.elfmcys.yesstevemodel.client.gui.button;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.util.ComponentUtil;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.NetworkHandler;
import com.github.tartaricacid.touhoulittlemaid.network.message.YsmMaidModelPackage;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/**
 * 女仆专用贴图按钮（1.20.1 Forge → 26.3 Fabric 移植）。
 *
 * <p>26.3 适配点：
 * <ul>
 *   <li>不再像 1.20.1 那样 {@code new EntityMaid(level)} 造一个假实体来承载选择（26.3 构造签名不同且没必要），
 *       直接保存真实女仆引用，点击时写它的 capability 并把 maidId 发给服务端。</li>
 *   <li>贴图名从 {@code modelAssembly.getAnimationBundle().getTextures().getKeyAt(textureIndex)} 取
 *       （{@code OrderedStringMap.getKeyAt(int)} 在 26.3 仍存在）。</li>
 *   <li>点击回调由旧版无参 {@code onPress()} 改为 {@link #onPress(InputWithModifiers)}；
 *       Forge Capability → {@link MaidCapabilityClientStore#get(EntityMaid)}；
 *       {@code YsmMaidModelMessage} → {@link YsmMaidModelPackage} /
 *       {@link NetworkHandler#sendToServer}。</li>
 * </ul>
 */
public class TouhouMaidTextureButton extends TextureButton {

    private final EntityMaid maid;
    private final String modelId;
    private final String textureName;
    private final Component displayComponent;

    public TouhouMaidTextureButton(int x, int y, PlayerPreviewEntity previewEntity, EntityMaid maid,
                                   int textureIndex, ModelAssembly modelAssembly) {
        super(x, y, previewEntity, modelAssembly);
        this.maid = maid;
        this.modelId = previewEntity.getModelId();
        this.textureName = modelAssembly.getAnimationBundle().getTextures().getKeyAt(textureIndex);
        this.displayComponent = ComponentUtil.getDisplayName(modelAssembly, this.modelId);
        previewEntity.initModelWithTexture(this.modelId, this.textureName);
    }

    /** 26.3 按钮回调带 InputWithModifiers 参数。 */
    @Override
    public void onPress(InputWithModifiers input) {
        MaidCapabilityClientStore.get(this.maid).ifPresent(cap -> {
            cap.setYsmModel(this.modelId, this.textureName);
            NetworkHandler.sendToServer(new YsmMaidModelPackage(this.maid.getId(), this.modelId, this.textureName, this.displayComponent));
        });
    }
}
