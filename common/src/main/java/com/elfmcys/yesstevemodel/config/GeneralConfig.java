package com.elfmcys.yesstevemodel.config;

import com.elfmcys.yesstevemodel.config.ConfigSpec.BooleanValue;
import com.elfmcys.yesstevemodel.config.ConfigSpec.Builder;
import com.elfmcys.yesstevemodel.config.ConfigSpec.DoubleValue;
import com.elfmcys.yesstevemodel.config.ConfigSpec.EnumValue;
import com.elfmcys.yesstevemodel.config.ConfigSpec.StringValue;

public class GeneralConfig {

    public static BooleanValue DISCLAIMER_SHOW;

    public static BooleanValue PRINT_ANIMATION_ROULETTE_MSG;

    public static BooleanValue DISABLE_SELF_MODEL;

    public static BooleanValue DISABLE_OTHER_MODEL;

    public static BooleanValue DISABLE_SELF_HANDS;

    public static BooleanValue DISABLE_PROJECTILE_MODEL;

    public static BooleanValue DISABLE_VEHICLE_MODEL;

    public static BooleanValue DISABLE_EXTERNAL_FP_ANIM;
    public static EnumValue<VanillaElytraMode> SHOW_VANILLA_ELYTRA;

    public enum VanillaElytraMode { OFF, ALEX_STEVE, AUTO, ALL }

    public static DoubleValue SOUND_VOLUME;

    public static BooleanValue SHOW_MODEL_ID_FIRST;

    public static BooleanValue SOPHISTICATEDBACKPACK;

    public static BooleanValue PARCOOL;

    public static BooleanValue LAZY_MODEL_LOADING;
    public static EnumValue<AnimationLod> ANIMATION_LOD;
    public static DoubleValue PREVIEW_RESOLUTION;

    public enum AnimationLod { OFF, BALANCED, AGGRESSIVE }

    public static BooleanValue FORCE_CLIENT_MODE;

    public static DoubleValue HANDSHAKE_TIMEOUT;

    public static DoubleValue SEARCH_SUGGESTION_COUNT;

    public static EnumValue<RouletteSettingsMode> ROULETTE_SETTINGS_MODE;

    public static EnumValue<RouletteMode> ROULETTE_MODE;

    public static BooleanValue BLUR_GUI;

    public static EnumValue<TextureScreenMode> TEXTURE_SCREEN_MODE;

    public static EnumValue<ModelInfoScreenMode> MODEL_INFO_SCREEN_MODE;

    public enum RouletteSettingsMode {
        MODERN,
        CLASSIC
    }

    public enum RouletteMode {
        MODERN,
        CLASSIC
    }

    public enum TextureScreenMode {
        MODERN,
        CLASSIC
    }

    public enum ModelInfoScreenMode {
        MODERN,
        CLASSIC
    }

    public static boolean effectiveModernRoulette() {
        if (ROULETTE_MODE == null || ROULETTE_SETTINGS_MODE == null) return false;
        return ROULETTE_MODE.get() == RouletteMode.MODERN && ROULETTE_SETTINGS_MODE.get() == RouletteSettingsMode.MODERN;
    }

    public static ConfigSpec buildSpec(java.nio.file.Path file) {
        Builder builder = ConfigSpec.builder(file);
        defineGeneral(builder);
        ExtraPlayerRenderConfig.define(builder);
        LoadingStateConfig.define(builder);
        return builder.build();
    }

    public static void defineGeneral(Builder builder) {
        builder.push("general");
        builder.comment("Whether to display disclaimer GUI");
        DISCLAIMER_SHOW = builder.define("DisclaimerShow", true);
        builder.comment("Whether to print animation roulette play message");
        PRINT_ANIMATION_ROULETTE_MSG = builder.define("PrintAnimationRouletteMsg", false);
        builder.comment("Prevents rendering of self player's model");
        DISABLE_SELF_MODEL = builder.define("DisableSelfModel", false);
        builder.comment("Prevents rendering of other player's model");
        DISABLE_OTHER_MODEL = builder.define("DisableOtherModel", false);
        builder.comment("Prevents rendering of self player's hand");
        DISABLE_SELF_HANDS = builder.define("DisableSelfHands", false);
        builder.comment("Prevents rendering of projectile model");
        DISABLE_PROJECTILE_MODEL = builder.define("DisableProjectileModel", false);
        builder.comment("Prevents rendering of vehicle model");
        DISABLE_VEHICLE_MODEL = builder.define("DisableVehicleModel", false);
        builder.comment("Disable first person animation from other mods.");
        DISABLE_EXTERNAL_FP_ANIM = builder.define("DisableExternalFirstPersonAnim", false);
        builder.comment("实验性：仅控制 YSM 模型上的原版鞘翅层，不影响滑翔或模型自己的动画。",
                "OFF：不显示。ALEX_STEVE（默认）：仅内置 Alex / Steve。",
                "AUTO：按官方规则，仅在模型有有效的动画后鞘翅定位矩阵时显示；不根据飞行动画名猜测。",
                "不默认使用 AUTO：有效定位只说明有挂点，不能判断模型是否已有自定义飞行表现，可能同时显示两者。",
                "ALL：所有模型都允许显示，定位无效时使用原版背部挂点，可能与自定义几何重叠。",
                "所有挡位均不会给没有翅膀装备资源的胸部物品添加翅膀。");
        SHOW_VANILLA_ELYTRA = builder.defineEnum("ShowVanillaElytra", VanillaElytraMode.ALEX_STEVE,
                VanillaElytraMode.OFF, VanillaElytraMode.AUTO);
        builder.remove("UseCompatibilityRenderer");
        builder.remove("UseGpuRenderer");
        LAZY_MODEL_LOADING = builder.define("LazyModelLoading", true);
        ANIMATION_LOD = builder.defineEnum("AnimationLod", AnimationLod.OFF);
        builder.remove("ModelRenderDistance");
        builder.remove("MaxRenderedModels");
        PREVIEW_RESOLUTION = builder.defineInRange("PreviewResolution", 100.0, 25.0, 100.0);
        builder.comment("Always use client-only mode");
        FORCE_CLIENT_MODE = builder.define("ForceClientMode", false);
        builder.comment("Seconds to wait for the server to answer the handshake.");
        HANDSHAKE_TIMEOUT = builder.defineInRange("HandshakeTimeout", 5.0d, 1.0d, 60.0d);
        builder.comment("Maximum entries shown at search list.");
        SEARCH_SUGGESTION_COUNT = builder.defineInRange("SearchSuggestionCount", 8.0d, 1.0d, 30.0d);
        ROULETTE_SETTINGS_MODE = builder.defineEnum("RouletteSettingsMode", RouletteSettingsMode.MODERN);
        ROULETTE_MODE = builder.defineEnum("RouletteMode", RouletteMode.CLASSIC);
        BLUR_GUI = builder.define("BlurGui", true);
        TEXTURE_SCREEN_MODE = builder.defineEnum("TextureScreenMode", TextureScreenMode.MODERN);
        MODEL_INFO_SCREEN_MODE = builder.defineEnum("ModelInfoScreenMode", ModelInfoScreenMode.MODERN);
        builder.comment("The amount of volume when the animation is played.");
        SOUND_VOLUME = builder.defineInRange("SoundVolume", 100.0d, 0.0d, 100.0d);
        builder.comment("Whether to display model ID first in the model selection screen, instead of the model name filled in by the model author.");
        SHOW_MODEL_ID_FIRST = builder.define("ShowModelIdFirst", false);
        builder.pop();
        builder.push("Integration");
        SOPHISTICATEDBACKPACK = builder.define("SophisticatedBackpack", true);
        PARCOOL = builder.define("Parcool", true);
        builder.pop();
    }
}
