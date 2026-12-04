package com.elfmcys.yesstevemodel.command;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.client.animation.molang.struct.RoamingStruct;
import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.client.entity.GeoEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.IAnimationController;
import com.elfmcys.yesstevemodel.client.renderer.AnimationDebugOverlay;
import com.elfmcys.yesstevemodel.command.subcommands.client.WatchCommand;
import com.elfmcys.yesstevemodel.command.subcommands.client.DebugCommand;
import com.elfmcys.yesstevemodel.command.subcommands.client.MoLangCommand;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.binding.ContextBinding;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.resource.GeckoLibCache;
import com.elfmcys.yesstevemodel.client.entity.RoamingPropertyHolder;
import com.elfmcys.yesstevemodel.molang.runtime.Struct;
import com.elfmcys.yesstevemodel.util.YSMMessageFormatter;
import com.google.common.collect.Sets;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
//#if MC>=260400
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
//#else
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.synchronization.SuggestionProviders;
//#endif
import net.minecraft.resources.Identifier;
import rip.ysm.api.PlatformAPI;

import java.util.HashSet;
import java.util.Optional;
import java.util.stream.Collectors;

public class RootClientCommand {

    private static final String ROOT_NAME = "ysmclient";

    //#if MC>=260400
    public static final SuggestionProvider<CommandSourceStack> VARS_SUGGESTION_PROVIDER = SuggestionProviders.serverOnly((server, context, builder) -> {
    //#else
    public static final SuggestionProvider<CommandSourceStack> VARS_SUGGESTION_PROVIDER = SuggestionProviders.register(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "vars"), (context, builder) -> {
    //#endif
        if (!PlatformAPI.isServer()) {
            return getActiveGeoModel().map(geo -> {
                HashSet<String> set = Sets.newHashSet();
                geo.getEvaluationContext().forEachPropertyName(str -> set.add(String.format("v.%s", str)));
                if (geo instanceof RoamingPropertyHolder) {
                    Struct struct = ((RoamingPropertyHolder) geo).getServerVarContainer();
                    if (struct instanceof RoamingStruct roamingStruct) {
                        roamingStruct.forEachVar(str2 -> {
                            if (roamingStruct.getProperty(StringPool.getName(str2)) != null) {
                                set.add(String.format("v.roaming.%s", str2));
                            }
                        });
                    }
                }
                GeckoLibCache.getGlobalBindings().forEach((namespace, obj) -> {
                    if (obj instanceof ContextBinding) {
                        ((ContextBinding) obj).getKeys().forEach(key -> {
                            set.add(String.format("%s.%s", namespace, key));
                        });
                    }
                });
                for (String s : geo.getModelAssembly().getExpressionCache().getFunctions().keySet()) {
                    set.add(String.format("fn.%s", s));
                }
                return suggest(set, builder);
            }).orElseGet(Suggestions::empty);
        }
        return Suggestions.empty();
    });

    //#if MC>=260400
    public static final SuggestionProvider<CommandSourceStack> CONTROLLERS_SUGGESTION_PROVIDER = SuggestionProviders.serverOnly((server, commandContext, suggestionsBuilder) -> {
    //#else
    public static final SuggestionProvider<CommandSourceStack> CONTROLLERS_SUGGESTION_PROVIDER = SuggestionProviders.register(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "controllers"), (commandContext, suggestionsBuilder) -> {
    //#endif
        if (!PlatformAPI.isServer()) {
            return getActiveGeoModel().map(geo -> suggest(geo.getAnimationData().getAnimationControllers().stream().map(IAnimationController::getName).collect(Collectors.toSet()), suggestionsBuilder)).orElseGet(Suggestions::empty);
        }
        return Suggestions.empty();
    });

    public static void registerClientCommands(CommandDispatcher<CommandSourceStack> commandDispatcher) {
        //#if MC>=260400
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ROOT_NAME);
        //#else
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ROOT_NAME).requires(commandSourceStack -> YSMMessageFormatter.isCurrentClientPlayer(commandSourceStack.getEntity()));
        //#endif
        root.then(MoLangCommand.register());
        root.then(WatchCommand.register());
        root.then(DebugCommand.register());
        commandDispatcher.register(root);
    }

    public static Command<CommandSourceStack> localOnly(Command<CommandSourceStack> command) {
        // 单机主人的身份不是可同步的原版权限条件；在执行处保留原来的限制。
        return context -> YSMMessageFormatter.isCurrentClientPlayer(context.getSource().getEntity()) ? command.run(context) : 0;
    }

    private static Optional<GeoEntity<?>> getActiveGeoModel() {
        LocalPlayer localPlayer;
        GeoEntity<?> geoEntity = AnimationDebugOverlay.getActiveModel();
        if (geoEntity == null && (localPlayer = Minecraft.getInstance().player) != null) {
            geoEntity = PlayerCapability.get(localPlayer).orElse(null);
        }
        return Optional.ofNullable(geoEntity);
    }

    private static java.util.concurrent.CompletableFuture<Suggestions> suggest(Iterable<String> values, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        //#if MC>=260400
        return SuggestionContext.suggest(values, builder);
        //#else
        return SharedSuggestionProvider.suggest(values, builder);
        //#endif
    }

}
