package network.wilburn.hoaviolation.hoa;

import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import network.wilburn.hoaviolation.Config;
import network.wilburn.hoaviolation.block.MailboxBlockEntity;

/**
 * {@code /hoa inspect} (operators): inspects the lot you are standing on right now instead of waiting for dawn,
 * inspector and all. Handy for trying the HOA out.
 */
public final class HoaCommand {
    private HoaCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("hoa")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("inspect").executes(context -> inspect(context.getSource()))));
    }

    private static int inspect(CommandSourceStack source) throws CommandSyntaxException {
        if (!Config.HOA_ENABLED.get()) {
            source.sendFailure(Component.translatable("command.hoaviolation.disabled"));
            return 0;
        }
        ServerLevel level = source.getLevel();
        List<MailboxBlockEntity> lots = Lots.covering(level, BlockPos.containing(source.getPosition()));
        if (lots.isEmpty()) {
            source.sendFailure(Component.translatable("command.hoaviolation.no_lot"));
            return 0;
        }
        for (MailboxBlockEntity mailbox : lots) {
            LotSurvey.Result result = mailbox.inspect(level);
            source.sendSuccess(() -> Component.translatable("command.hoaviolation.inspected", mailbox.getOwnerName(),
                    result.tackiness(), Config.TACKINESS_LIMIT.get(), result.overgrownPercent(), Config.OVERGROWN_PERCENT.get(),
                    Component.translatable(result.anyViolation() ? "command.hoaviolation.notice" : "command.hoaviolation.clean")),
                    true);
        }
        return lots.size();
    }
}
