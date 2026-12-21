package corundum.rubinated_nether.content.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import corundum.rubinated_nether.utils.RealmAnchors;
import corundum.rubinated_nether.utils.RealmClock;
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
    private static final double SEARCH_START = 150.0;
    private static final double SEARCH_RADIUS = 2400.0;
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
        long[] anchors = RealmAnchors.positions(source.getLevel());
        double heat = RealmCompression.leylineHeat(x, y, z, anchors);
        double depth = RealmField.nullDepth(x, y, z, anchors);
        double value = RealmField.value(x, y, z, anchors);
        source.sendSuccess(() -> Component.literal(String.format("heat %.3f, null %.3f, field %.3f", heat, depth, value)), false);
        long wanted = RealmClock.raw();
        long shown = RealmClock.bucket();
        source.sendSuccess(() -> Component.literal("drift step: clock " + wanted + ", built " + shown + ", behind " + (wanted - shown)), false);
        return Mth.floor(value * 100.0);
    }

    private static int locate(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        long[] anchors = RealmAnchors.positions(source.getLevel());
        double fromX = source.getPosition().x;
        double fromY = source.getPosition().y;
        double fromZ = source.getPosition().z;
        double best = Double.MAX_VALUE;
        double bestX = 0.0;
        double bestY = 0.0;
        double bestZ = 0.0;
        for (double radius = SEARCH_START; best == Double.MAX_VALUE && radius <= SEARCH_RADIUS; radius *= 2.0) {
            for (RealmField.Absence absence : RealmField.absences(fromX, fromY, fromZ, radius, anchors)) {
                double sq = absence.centre().distanceToSqr(fromX, fromY, fromZ);
                if (sq < best && sq <= radius * radius) {
                    best = sq;
                    bestX = absence.centre().x;
                    bestY = absence.centre().y;
                    bestZ = absence.centre().z;
                }
            }
        }
        if (best == Double.MAX_VALUE) {
            throw ERROR_NONE.create();
        }
        BlockPos target = BlockPos.containing(bestX, bestY, bestZ);
        int blocks = Mth.floor(Math.sqrt(best));
        MutableComponent coordinates = ComponentUtils.wrapInSquareBrackets(
                Component.translatable("chat.coordinates", target.getX(), target.getY(), target.getZ())
        ).withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tp @s " + target.getX() + " " + target.getY() + " " + target.getZ()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("chat.coordinates.tooltip"))));
        source.sendSuccess(() -> Component.literal("Nearest deep null space is at ")
                .append(coordinates)
                .append(" (" + blocks + " blocks away)"), false);
        return blocks;
    }
}
