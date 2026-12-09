package com.elfmcys.yesstevemodel.client.renderer;

import com.google.common.collect.MapMaker;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** 同一玩家在世界、背包和纸娃娃中有独立的渲染状态，不按实体身份共享视图。 */
public final class PlayerPreviewView {
    private static final Map<EntityRenderState, PlayerPreviewView> VIEWS = new MapMaker().weakKeys().makeMap();
    private static final PlayerPreviewView PAPERDOLL = new PlayerPreviewView(null);

    public record Rotation(float bodyYaw, float pitch, float relativeHeadYaw) {}

    private final @Nullable Rotation rotation;

    private PlayerPreviewView(@Nullable Rotation rotation) {
        this.rotation = rotation;
    }

    public static void registerPortrait(LivingEntityRenderState state) {
        if (state instanceof AvatarRenderState) {
            VIEWS.put(state, new PlayerPreviewView(new Rotation(state.bodyRot, state.xRot, state.yRot)));
        }
    }

    static void registerPaperdoll(EntityRenderState state) {
        VIEWS.put(state, PAPERDOLL);
    }

    public static boolean isPaperdoll(@Nullable EntityRenderState state) {
        return state != null && VIEWS.get(state) == PAPERDOLL;
    }

    /** 包含登记过的肖像和纸娃娃。 */
    public static boolean isGuiPreview(@Nullable EntityRenderState state) {
        return state != null && VIEWS.containsKey(state);
    }

    static @Nullable Rotation portraitRotation(@Nullable EntityRenderState state) {
        PlayerPreviewView view = state == null ? null : VIEWS.get(state);
        return view == null ? null : view.rotation;
    }

    static float paperdollYawCorrection(@Nullable EntityRenderState state, float modelBodyYaw) {
        // PiP 已用原版 bodyRot 预旋转。仅在 YSM 接管时补上两种求值的差值。
        return state instanceof AvatarRenderState avatar && isPaperdoll(state) ? modelBodyYaw - avatar.bodyRot : 0.0f;
    }
}
