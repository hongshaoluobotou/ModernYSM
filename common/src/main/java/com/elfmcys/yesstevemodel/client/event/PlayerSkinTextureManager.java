package com.elfmcys.yesstevemodel.client.event;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.event.api.SpecialPlayerRenderEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import rip.ysm.api.PlatformAPI;

public class PlayerSkinTextureManager {

    private static final String STEVE_TEXTURE_ID = "misc/2_steve";

    private static final String ALEX_TEXTURE_ID = "misc/1_alex";

    private PlayerSkinTextureManager() {
    }

    public static void register() {
        if (PlatformAPI.isServer()) {
            return;
        }
        SpecialPlayerRenderEvent.EVENT.register(PlayerSkinTextureManager::onRenderTexture);
    }

    private static boolean onRenderTexture(SpecialPlayerRenderEvent event) {
        if (!YesSteveModel.isAvailable()) {
            return true;
        }
        Player player = event.getPlayer();
        // 模型卡片和材质预览应显示模型包的贴图，而不是假玩家 UUID 对应的原版皮肤。
        if (!PlayerPreviewEntity.isPreviewPlayer(player)
                && player instanceof AbstractClientPlayer abstractClientPlayer
                && isAlexOrSteve(event.getModelId())) {
            event.setTextureLocation(abstractClientPlayer.getSkin().body().texturePath());
        }
        return true;
    }

    public static boolean isAlexOrSteve(String modelId) {
        return STEVE_TEXTURE_ID.equals(modelId) || ALEX_TEXTURE_ID.equals(modelId);
    }
}
