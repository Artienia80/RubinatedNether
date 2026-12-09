package corundum.rubinated_nether.content.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import corundum.rubinated_nether.utils.RealmAnchors;
import corundum.rubinated_nether.utils.RealmCompression;
import corundum.rubinated_nether.utils.RealmField;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

public class RealmFieldCommand {
    private static final double SEARCH_RADIUS = 3000.0;
    private static final double SEARCH_STEP = 25.0;
    private static final SimpleCommandExceptionType ERROR_NONE = new SimpleCommandExceptionType(
            Component.literal("No deep null space within " + (int) SEARCH_RADIUS + " blocks")
    );

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("rnfield")
                        .requires(source -> source.hasPermission(2))
                        .executes(RealmFieldCommand::report)
                        .then(Commands.literal("locate").executes(RealmFieldCommand::locate))
        );
    }

    private static int report(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        double x = source.getPosition().x;
        double y = source.getPosition().y;
        double z = source.getPosition().z;
        double anchor = RealmAnchors.nearestDistance(source.getLevel(), x, y, z);
        double heat = RealmCompression.leylineHeat(x, z);
        double depth = RealmField.nullDepth(x, z);
        double value = RealmField.value(x, z, anchor);
        source.sendSuccess(() -> Component.literal(String.format("heat %.3f, null %.3f, field %.3f", heat, depth, value)), false);
        return Mth.floor(value * 100.0);
    }

    private static int locate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        double fromX = source.getPosition().x;
        double fromZ = source.getPosition().z;
        double best = Double.MAX_VALUE;
        double bestX = 0.0;
        double bestZ = 0.0;
        for (double dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx += SEARCH_STEP) {
            for (double dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz += SEARCH_STEP) {
                double sq = dx * dx + dz * dz;
                if (sq >= best || sq > SEARCH_RADIUS * SEARCH_RADIUS) {
                    continue;
                }
                if (RealmField.nullDepth(fromX + dx, fromZ + dz) >= 0.95) {
                    best = sq;
                    bestX = fromX + dx;
                    bestZ = fromZ + dz;
                }
            }
        }
        if (best == Double.MAX_VALUE) {
            throw ERROR_NONE.create();
        }
        BlockPos target = BlockPos.containing(bestX, source.getLevel().getSeaLevel(), bestZ);
        int blocks = Mth.floor(Math.sqrt(best));
        MutableComponent coordinates = ComponentUtils.wrapInSquareBrackets(
                Component.translatable("chat.coordinates", target.getX(), "~", target.getZ())
        ).withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tp @s " + target.getX() + " ~ " + target.getZ()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.literal("Nearest deep null space is at ")
                .append(coordinates)
                .append(" (" + blocks + " blocks away)"), false);
        return blocks;
    }
}
