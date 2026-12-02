package me.playgamesgo.playdeltaupdater.platform.fabric;

//? if fabric {

import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        PlayDeltaUpdater.onInitializeClient();
    }
}
//?}
