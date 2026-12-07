package com.elfmcys.yesstevemodel.geckolib3.geo;

import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;

/** 酒狐卡片的旧版特调，先注释掉了，留作历史对照，不参与渲染。 */
record PreviewBackdrop(String bone, float shade) {
    static final PreviewBackdrop NONE = new PreviewBackdrop(null, 1.0f);

    static PreviewBackdrop forPlayer(PlayerPreviewEntity preview) {
        return NONE;
    }

    /*
    旧版按模型 ID 隐藏或染色的方案。保留以便对照，不作为官方渲染规则。
    // 官方模型卡片在这些幕布的位置露出卡片底色；仅在卡片中隐藏对应的幕布。
    private static final PreviewBackdrop CLIPPED_CURTAIN = new PreviewBackdrop("white_curtain", 0.0f);
    // 卡片的取景独立于动画测试，暂保留卡片背景的兼容色值。
    private static final PreviewBackdrop CARD_GRAY = new PreviewBackdrop("bai", 146.0f / 255.0f);
    // 宇航员保留官方的浅灰（209 → 207），不套用深灰背景板的色值。
    private static final PreviewBackdrop LIGHT_CARD_GRAY = new PreviewBackdrop("white_curtain", 253.0f / 255.0f);

    static PreviewBackdrop forPlayer(PlayerPreviewEntity preview) {
        if (!preview.getAnimationStateMachine().isCurrentAnimation("gui")) {
            return NONE;
        }
        return switch (preview.getModelId()) {
            case "wine_fox/01_taisho_maid", "wine_fox/04_kongfu", "wine_fox/19_nine_tailed" ->
                    preview.isModelCard() ? CLIPPED_CURTAIN : NONE;
            case "wine_fox/03_astronaut" -> preview.isModelCard() ? LIGHT_CARD_GRAY : NONE;
            case "wine_fox/02_new_year", "wine_fox/05_magical", "wine_fox/12_little",
                 "wine_fox/14_momo", "wine_fox/18_wedding" ->
                    // 动画测试的幕布由骨骼法线自然着色，再乘旧色值会压暗两次。
                    preview.isModelCard() ? CARD_GRAY : NONE;
            default -> NONE;
        };
    }
    */
}
