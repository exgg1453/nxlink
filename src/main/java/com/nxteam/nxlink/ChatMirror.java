package com.nxteam.nxlink;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

public final class ChatMirror {

    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static final char[] SEPARATORS = {':', '>', '»', '|', '-'};

    private static int cooldown;
    private static String lastSent = "";

    private ChatMirror() {
    }

    public static void register() {
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            if (!LinkConfig.mirrorChat || !LinkManager.isLinked()) {
                return;
            }
            if (sender == null || !LinkManager.matchesTarget(sender.getName())) {
                return;
            }
            enqueue(message.getString());
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !LinkConfig.mirrorChat || !LinkManager.isLinked()) {
                return;
            }
            String extracted = extractFromServerFormat(message.getString());
            if (extracted != null) {
                enqueue(extracted);
            }
        });
    }

    private static String extractFromServerFormat(String raw) {
        String target = LinkManager.getTargetName();
        if (target == null || raw == null || raw.isEmpty()) {
            return null;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && raw.contains(client.player.getGameProfile().getName())) {
            return null;
        }

        int index = raw.toLowerCase(Locale.ROOT).indexOf(target.toLowerCase(Locale.ROOT));
        if (index < 0) {
            return null;
        }

        String rest = raw.substring(index + target.length());
        int separator = -1;
        for (int i = 0; i < rest.length() && i < 24; i++) {
            char current = rest.charAt(i);
            if (isSeparator(current)) {
                separator = i;
                break;
            }
        }

        if (separator < 0) {
            return null;
        }

        return rest.substring(separator + 1).trim();
    }

    private static boolean isSeparator(char value) {
        for (char separator : SEPARATORS) {
            if (separator == value) {
                return true;
            }
        }
        return false;
    }

    private static void enqueue(String content) {
        String cleaned = clean(content);
        if (cleaned.isEmpty() || cleaned.equals(lastSent)) {
            return;
        }
        if (QUEUE.size() >= LinkConfig.CHAT_QUEUE_LIMIT) {
            return;
        }
        QUEUE.addLast(cleaned);
    }

    private static String clean(String content) {
        if (content == null) {
            return "";
        }
        String result = content.trim();
        if (result.startsWith("/")) {
            return "";
        }
        if (result.length() > 200) {
            result = result.substring(0, 200);
        }
        return result;
    }

    public static void onClientTick(MinecraftClient client) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (QUEUE.isEmpty() || client.player == null) {
            return;
        }

        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null) {
            return;
        }

        String message = QUEUE.pollFirst();
        if (message == null || message.isEmpty()) {
            return;
        }

        handler.sendChatMessage(message);
        lastSent = message;
        cooldown = LinkConfig.CHAT_COOLDOWN_TICKS;
    }

    public static void clearQueue() {
        QUEUE.clear();
        lastSent = "";
        cooldown = 0;
    }
}
