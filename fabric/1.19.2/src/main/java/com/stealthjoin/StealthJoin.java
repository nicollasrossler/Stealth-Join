package com.stealthjoin;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public class StealthJoin implements ModInitializer {
    public static final String MOD_ID = "stealthjoin";

    @Override
    public void onInitialize() {
        HiddenPlayers.init(FabricLoader.getInstance().getConfigDir());
        ServerLifecycleEvents.SERVER_STARTING.register(server -> HiddenPlayers.load());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> NoJoinCommand.register(dispatcher));
    }
}
