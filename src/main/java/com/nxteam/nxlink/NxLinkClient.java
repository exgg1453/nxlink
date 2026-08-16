package com.nxteam.nxlink;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class NxLinkClient implements ClientModInitializer {

    public static final String MOD_ID = "nxlink";

    @Override
    public void onInitializeClient() {
        LinkCommand.register();
        ChatMirror.register();

        ClientTickEvents.START_CLIENT_TICK.register(LinkManager::onClientTick);
        ClientTickEvents.END_CLIENT_TICK.register(ChatMirror::onClientTick);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            LinkManager.unlink();
            ChatMirror.clearQueue();
        });
    }
}
