package me.playgamesgo.playdeltaupdater.platform.fabric;

//? if fabric {

import me.playgamesgo.playdeltaupdater.platform.MultiLoaderUtil;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public final class FabricLoaderUtil implements MultiLoaderUtil {
    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevEnv() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public Path getGameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
//?}
