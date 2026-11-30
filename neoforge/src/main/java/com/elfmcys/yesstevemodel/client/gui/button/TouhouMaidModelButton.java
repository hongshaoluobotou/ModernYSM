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
 * 女仆专用模型按钮（1.20.1 Forge → 26.3 Fabric 移植）。
 *
 * <p>26.3 适配点：
 * <ul>
 *   <li>按钮点击回调由旧版无参 {@code onPress()} 改为 {@link #onPress(InputWithModifiers)}。</li>
 *   <li>Forge Capability（{@code MaidCapabilityProvider.MAID_CAP}）改为
 *       {@link MaidCapabilityClientStore#get(EntityMaid)} 客户端侧存储。</li>
 *   <li>网络包改名：{@code YsmMaidModelMessage} + {@code CHANNEL.sendToServer} →
 *       {@link YsmMaidModelPackage} + {@link NetworkHandler#sendToServer}（26.3 自定义载荷）。</li>
 * </ul>
 */
public class TouhouMaidModelButton extends ModelButton {

    private final EntityMaid maid;

    public TouhouMaidModelButton(int x, int y, boolean isAuthLocked, PlayerPreviewEntity previewEntity,
                                 ModelAssembly modelAssembly, EntityMaid maid, String targetModelId) {
        super(x, y, isAuthLocked, previewEntity, modelAssembly, targetModelId);
        this.maid = maid;
    }

    /** 26.3 按钮回调带 InputWithModifiers 参数；已收藏/鉴权锁定的模型不可选。 */
    @Override
    public void onPress(InputWithModifiers input) {
        if (this.isStarred) {
            return;
        }
        String modelId = this.modelIdHolder.getModelId();
        String texture = this.modelIdHolder.getCurrentTextureName();
        Component name = ComponentUtil.getDisplayName(this.renderContext, modelId);
        MaidCapabilityClientStore.get(this.maid).ifPresent(cap -> {
            cap.setYsmModel(modelId, texture);
            NetworkHandler.sendToServer(new YsmMaidModelPackage(this.maid.getId(), modelId, texture, name));
        });
    }
}
