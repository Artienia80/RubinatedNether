package corundum.rubinated_nether.content.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import corundum.rubinated_nether.misc.RNAttachments;
import corundum.rubinated_nether.utils.RealmSanity;
import corundum.rubinated_nether.utils.RealmSanityState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.function.IntUnaryOperator;

public class SanityCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        int max = RealmSanityState.ICONS;
        dispatcher.register(
                Commands.literal("sanity")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(targets(Commands.argument("value", IntegerArgumentType.integer(-max, max)),
                                        context -> {
                                            int value = IntegerArgumentType.getInteger(context, "value");
                                            return current -> value;
                                        })))
                        .then(Commands.literal("add")
                                .then(targets(Commands.argument("amount", IntegerArgumentType.integer(-2 * max, 2 * max)),
                                        context -> {
                                            int amount = IntegerArgumentType.getInteger(context, "amount");
                                            return current -> current + amount;
                                        })))
                        .then(targets(Commands.literal("reset"), context -> current -> max))
        );
    }

    private interface Change {
        IntUnaryOperator of(CommandContext<CommandSourceStack> context);
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T targets(T node, Change change) {
        return node
                .executes(context -> run(context.getSource(), List.of(context.getSource().getPlayerOrException()), change.of(context)))
                .then(Commands.argument("player", EntityArgument.players())
                        .executes(context -> run(context.getSource(), EntityArgument.getPlayers(context, "player"), change.of(context))));
    }

    private static int run(CommandSourceStack source, Collection<ServerPlayer> players, IntUnaryOperator change) throws CommandSyntaxException {
        int result = 0;
        for (ServerPlayer player : players) {
            result = RealmSanity.set(player, change.applyAsInt(player.getData(RNAttachments.SANITY).value()));
            int value = result;
            source.sendSuccess(() -> Component.literal(player.getDisplayName().getString() + "'s sanity is now " + value), true);
        }
        return result;
    }
}
