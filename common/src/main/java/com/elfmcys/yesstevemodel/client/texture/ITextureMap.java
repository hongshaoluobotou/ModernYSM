package com.elfmcys.yesstevemodel.client.texture;

import rip.ysm.compat.oculus.ShadersTextureType;

import java.util.Map;

public interface ITextureMap {
    Map<ShadersTextureType, ? extends OuterFileTexture> getSuffixTextures();
}