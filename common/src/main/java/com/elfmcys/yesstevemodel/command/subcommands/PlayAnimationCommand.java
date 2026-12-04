package com.elfmcys.yesstevemodel.command.subcommands;

import com.elfmcys.yesstevemodel.event.CommandRegistry;
import com.elfmcys.yesstevemodel.capability.ModelInfoCapability;
import com.mojang.brigadier.Command;
//#if MC>=260400
import static net.minecraft.commands.arguments.StringArgument.getString;
import static net.minecraft.commands.arguments.StringArgument.string;
//#else
import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.string;
//#endif
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class PlayAnimationCommand {

    private static final String PLAY_NAME = "play";

    private static final String TARGETS_NAME = "targets";

    private static final String ANIMATION_NAME = "animation";

    private static final String STOP = "stop";

    public static LiteralArgumentBuilder<CommandSourceStack> register() {
        LiteralArgumentBuilder<CommandSourceStack> play = Commands.literal(PLAY_NAME).requires(CommandRegistry.gamemasterPermission());
        play.then(Commands.argument(TARGETS_NAME, EntityArgument.players()).then(Commands.argument(ANIMATION_NAME, string()).suggests(CommandRegistry.ANIMATION_NAMES).executes(PlayAnimationCommand::playAnimation)));
        return play;
    }

    private static int playAnimation(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, TARGETS_NAME);
        String animation = getString(context, ANIMATION_NAME);
        players.forEach(player -> ModelInfoCapability.get(player).ifPresent(cap -> {
            if (STOP.equals(animation)) {
                cap.stopAnimation(player);
            } else {
                cap.playAnimation(player, animation);
            }
        }));
        return Command.SINGLE_SUCCESS;
    }
}
