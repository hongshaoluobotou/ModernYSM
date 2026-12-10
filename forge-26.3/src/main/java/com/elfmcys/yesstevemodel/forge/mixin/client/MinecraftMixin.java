//#if MC>=260400
package com.elfmcys.yesstevemodel.forge.mixin.client;

import com.elfmcys.yesstevemodel.client.upload.UploadManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {

    // Forge 没有客户端停止事件；在纹理管理器和 GPU 设备关闭前释放上传的外部纹理。
    @Inject(method = "close", at = @At("HEAD"))
    private void ysm$releaseExternalTextures(CallbackInfo ci) {
        UploadManager.releaseExternalTextures();
    }
}
//#endif
