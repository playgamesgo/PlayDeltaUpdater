package me.playgamesgo.playdeltaupdater;

import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlayDeltaUpdater {
    public static final String MOD_ID = /*$ mod_id*/ "playdeltaupdater";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void onInitializeClient() {
        UpdateManager.init();
    }
}
