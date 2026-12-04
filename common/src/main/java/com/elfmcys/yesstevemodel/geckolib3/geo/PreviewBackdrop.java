package com.elfmcys.yesstevemodel.geckolib3.geo;

import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;

/** 内置酒狐包的旧版预览背景；不改变角色灯光，也不按骨骼名猜测第三方模型。 */
record PreviewBackdrop(String bone, float shade) {
    static final PreviewBackdrop NONE = new PreviewBackdrop(null, 1.0f);
    // 官方模型卡片在这些幕布的位置露出卡片底色；仅在卡片中隐藏对应的幕布。
    private static final PreviewBackdrop CLIPPED_CURTAIN = new PreviewBackdrop("white_curtain", 0.0f);
    // 同一块白板在卡片与动画测试中朝向不同，原先的亮度分别为 177、170。
    private static final PreviewBackdrop CARD_GRAY = new PreviewBackdrop("bai", 146.0f / 255.0f);
    private static final PreviewBackdrop ANIMATION_GRAY = new PreviewBackdrop("bai", 101.0f / 170.0f);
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
                    preview.isModelCard() ? CARD_GRAY : ANIMATION_GRAY;
            default -> NONE;
        };
    }
}
