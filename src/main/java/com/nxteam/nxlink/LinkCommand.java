package com.nxteam.nxlink;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public final class LinkCommand {

    private static final List<String> OPTIONS = List.of("actions", "items", "chat", "movement", "look");
    private static final List<String> SWING_MODES = List.of("auto", "attack", "use");

    private static final SuggestionProvider<FabricClientCommandSource> PLAYER_SUGGESTIONS = (context, builder) -> {
        MinecraftClient client = MinecraftClient.getInstance();
        List<String> names = new ArrayList<>();
        if (client.world != null && client.player != null) {
            for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
                String name = player.getGameProfile().getName();
                if (!name.equals(client.player.getGameProfile().getName())) {
                    names.add(name);
                }
            }
        }
        return CommandSource.suggestMatching(names, builder);
    };

    private LinkCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("link")
                        .executes(context -> status(context.getSource()))
                        .then(ClientCommandManager.literal("off")
                                .executes(LinkCommand::off))
                        .then(ClientCommandManager.literal("status")
                                .executes(context -> status(context.getSource())))
                        .then(ClientCommandManager.literal("toggle")
                                .then(ClientCommandManager.argument("option", StringArgumentType.word())
                                        .suggests((context, builder) -> CommandSource.suggestMatching(OPTIONS, builder))
                                        .executes(LinkCommand::toggle)))
                        .then(ClientCommandManager.literal("all")
                                .then(ClientCommandManager.argument("player", StringArgumentType.word())
                                        .suggests(PLAYER_SUGGESTIONS)
                                        .executes(LinkCommand::linkAll)))
                        .then(ClientCommandManager.literal("swing")
                                .then(ClientCommandManager.argument("mode", StringArgumentType.word())
                                        .suggests((context, builder) -> CommandSource.suggestMatching(SWING_MODES, builder))
                                        .executes(LinkCommand::swing)))
                        .then(ClientCommandManager.argument("player", StringArgumentType.word())
                                .suggests(PLAYER_SUGGESTIONS)
                                .executes(LinkCommand::linkPlayer))));
    }

    private static int linkPlayer(CommandContext<FabricClientCommandSource> context) {
        String name = StringArgumentType.getString(context, "player");
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && client.player.getGameProfile().getName().equalsIgnoreCase(name)) {
            context.getSource().sendFeedback(prefix("You cannot link to yourself.", Formatting.RED));
            return 0;
        }

        LinkManager.link(name);
        ChatMirror.clearQueue();
        context.getSource().sendFeedback(prefix("Linked to " + name + ". " + LinkConfig.describe(), Formatting.GREEN));
        return 1;
    }

    private static int linkAll(CommandContext<FabricClientCommandSource> context) {
        String name = StringArgumentType.getString(context, "player");
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null && client.player.getGameProfile().getName().equalsIgnoreCase(name)) {
            context.getSource().sendFeedback(prefix("You cannot link to yourself.", Formatting.RED));
            return 0;
        }

        LinkConfig.enableAll();
        LinkManager.link(name);
        ChatMirror.clearQueue();
        context.getSource().sendFeedback(prefix("Full mirror enabled for " + name + ".", Formatting.GREEN));
        context.getSource().sendFeedback(prefix(LinkConfig.describe(), Formatting.GRAY));
        return 1;
    }

    private static int off(CommandContext<FabricClientCommandSource> context) {
        LinkManager.unlink();
        ChatMirror.clearQueue();
        context.getSource().sendFeedback(prefix("Link disabled.", Formatting.YELLOW));
        return 1;
    }

    private static int status(FabricClientCommandSource source) {
        if (!LinkManager.isLinked()) {
            source.sendFeedback(prefix("Not linked. Use /link <player>.", Formatting.GRAY));
            return 1;
        }
        String visibility = LinkManager.isTargetVisible() ? "in range" : "out of range";
        source.sendFeedback(prefix("Target: " + LinkManager.getTargetName() + " (" + visibility + ")", Formatting.AQUA));
        source.sendFeedback(prefix(LinkConfig.describe(), Formatting.GRAY));
        return 1;
    }

    private static int toggle(CommandContext<FabricClientCommandSource> context) {
        String option = StringArgumentType.getString(context, "option");
        try {
            boolean value = LinkConfig.toggle(option);
            context.getSource().sendFeedback(prefix(option + " = " + value, Formatting.GREEN));
            return 1;
        } catch (IllegalArgumentException exception) {
            context.getSource().sendFeedback(prefix("Unknown option: " + option, Formatting.RED));
            return 0;
        }
    }

    private static int swing(CommandContext<FabricClientCommandSource> context) {
        String mode = StringArgumentType.getString(context, "mode").toUpperCase();
        try {
            LinkConfig.swingMode = LinkConfig.SwingMode.valueOf(mode);
            context.getSource().sendFeedback(prefix("Swing mode = " + mode.toLowerCase(), Formatting.GREEN));
            return 1;
        } catch (IllegalArgumentException exception) {
            context.getSource().sendFeedback(prefix("Unknown mode: " + mode.toLowerCase(), Formatting.RED));
            return 0;
        }
    }

    private static Text prefix(String message, Formatting formatting) {
        return Text.literal("[NX Link] ").formatted(Formatting.LIGHT_PURPLE)
                .append(Text.literal(message).formatted(formatting));
    }
}
