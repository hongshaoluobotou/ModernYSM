package com.elfmcys.yesstevemodel.event;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.client.ClientModelManager;
import com.elfmcys.yesstevemodel.command.RootClientCommand;
import com.elfmcys.yesstevemodel.command.RootCommand;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.Animation;
import com.elfmcys.yesstevemodel.model.ServerModelManager;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMap;
import net.minecraft.commands.CommandSourceStack;
//#if MC>=260400
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
//#else
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.synchronization.SuggestionProviders;
//#endif
import net.minecraft.resources.Identifier;
import rip.ysm.api.PlatformAPI;
import rip.ysm.api.event.CommandEvents;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.function.Predicate;

public final class CommandRegistry {

    private CommandRegistry() {
    }

    public static Predicate<CommandSourceStack> gamemasterPermission() {
        //#if MC>=260400
        // 命令树会同步权限条件，原版不接受任意 Predicate。
        return Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);
        //#else
        return source -> com.elfmcys.yesstevemodel.util.YSMMessageFormatter.hasCommandPermission(source, 2);
        //#endif
    }

    //#if MC>=260400
    public static final SuggestionProvider<CommandSourceStack> MODEL_IDS = SuggestionProviders.serverOnly((server, commandContext, suggestionsBuilder) -> {
    //#else
    public static final SuggestionProvider<CommandSourceStack> MODEL_IDS = SuggestionProviders.register(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "models"), (commandContext, suggestionsBuilder) -> {
    //#endif
        if (PlatformAPI.isServer()) {
            return suggest(ServerModelManager.getServerModelInfo().keySet().stream().map(CommandRegistry::escapeIfRequired).toList(), suggestionsBuilder);
        }
        return suggest(ClientModelManager.getModelAssemblyMap().keySet().stream().map(CommandRegistry::escapeIfRequired).toList(), suggestionsBuilder);
    });

    //#if MC>=260400
    public static final SuggestionProvider<CommandSourceStack> ANIMATION_NAMES = SuggestionProviders.serverOnly((server, commandContext, suggestionsBuilder) -> {
    //#else
    public static final SuggestionProvider<CommandSourceStack> ANIMATION_NAMES = SuggestionProviders.register(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "animations"), (commandContext, suggestionsBuilder) -> {
    //#endif
        if (PlatformAPI.isServer()) {
            return Suggestions.empty();
        }
        Object2ReferenceMap<String, Animation> map = ClientModelManager.getLocalModelContext().getAnimationBundle().getMainAnimations();
        HashSet<String> set = Sets.newHashSet();
        set.addAll(map.keySet().stream().map(CommandRegistry::escapeIfRequired).toList());
        set.add("stop");
        return suggest(set, suggestionsBuilder);
    });

    //#if MC>=260400
    public static final SuggestionProvider<CommandSourceStack> TEXTURE_IDS = SuggestionProviders.serverOnly((server, commandContext, suggestionsBuilder) -> {
    //#else
    public static final SuggestionProvider<CommandSourceStack> TEXTURE_IDS = SuggestionProviders.register(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "textures"), (commandContext, suggestionsBuilder) -> {
    //#endif
        String str = commandContext.getArgument("model_id", String.class);
        if (PlatformAPI.isServer()) {
            if (ServerModelManager.getServerModelInfo().containsKey(str)) {
                List<String> list = ServerModelManager.getServerModelInfo().get(str).getModelInfo().getTextures().stream().map(CommandRegistry::escapeIfRequired).collect(Collectors.toList());
                list.add(0, "-");
                return suggest(list, suggestionsBuilder);
            }
        } else if (ClientModelManager.getModelAssemblyMap().containsKey(str)) {
            List<String> list2 = ClientModelManager.getModelContext(str).map(context -> context.getAnimationBundle().getTextures().getKeys().stream().map(CommandRegistry::escapeIfRequired).collect(Collectors.toList())).orElseGet(Lists::newArrayList);
            list2.add(0, "-");
            return suggest(list2, suggestionsBuilder);
        }
        return Suggestions.empty();
    });

    public static void register() {
        // 客户端命令（FabricClientCommandSource）由加载器模块自行注册，见 fabric 侧 YesSteveModelFabricClient。
        CommandEvents.onRegisterCommands((dispatcher, registry, selection) -> {
            if (!YesSteveModel.isAvailable()) {
                RootCommand.registerFallbackCommands(dispatcher);
                return;
            }
            RootCommand.registerCommands(dispatcher);
            if (!PlatformAPI.isServer()) {
                RootClientCommand.registerClientCommands(dispatcher);
            }
        });
    }

    private static String escapeIfRequired(String str) {
        if (str.chars().allMatch(i -> StringReader.isAllowedInUnquotedString((char) i))) {
            return str;
        }
        return String.format("\"%s\"", str.replace("\"", "\\\"").replace("'", "\\'"));
    }

    private static java.util.concurrent.CompletableFuture<Suggestions> suggest(Iterable<String> values, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        //#if MC>=260400
        return SuggestionContext.suggest(values, builder);
        //#else
        return SharedSuggestionProvider.suggest(values, builder);
        //#endif
    }

}
