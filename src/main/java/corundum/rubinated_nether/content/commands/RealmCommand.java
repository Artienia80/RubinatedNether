package corundum.rubinated_nether.content.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import corundum.rubinated_nether.content.blocks.entities.RubinationAltarBlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class RealmCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("realm")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.players())
                                .then(Commands.literal("enter").executes(context -> run(context.getSource(), EntityArgument.getPlayers(context, "player"), true)))
                                .then(Commands.literal("exit").executes(context -> run(context.getSource(), EntityArgument.getPlayers(context, "player"), false))))
        );
    }

    private static int run(CommandSourceStack source, Collection<ServerPlayer> players, boolean enter) throws CommandSyntaxException {
        int changed = 0;
        for (ServerPlayer player : players) {
            boolean done = enter ? RubinationAltarBlockEntity.forceEnter(player) : RubinationAltarBlockEntity.forceExit(player);
            if (done) {
                changed++;
            }
        }
        int count = changed;
        String verb = enter ? "entered" : "exited";
        if (count == 0) {
            source.sendFailure(Component.literal(enter ? "Already in the realm" : "Not in the realm"));
        } else if (count == 1 && players.size() == 1) {
            String name = players.iterator().next().getDisplayName().getString();
            source.sendSuccess(() -> Component.literal(name + " " + verb + " the realm"), true);
        } else {
            source.sendSuccess(() -> Component.literal(count + " players " + verb + " the realm"), true);
        }
        return count;
    }
}
