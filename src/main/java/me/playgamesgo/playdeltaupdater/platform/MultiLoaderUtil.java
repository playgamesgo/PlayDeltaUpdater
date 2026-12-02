package me.playgamesgo.playdeltaupdater.platform;

import java.nio.file.Path;

//$ loader_util_import
import me.playgamesgo.playdeltaupdater.platform.fabric.FabricLoaderUtil;

public interface MultiLoaderUtil {
    MultiLoaderUtil INSTANCE = /*$ loader_util_inst*/ new FabricLoaderUtil();

    boolean isModLoaded(String modId);

    boolean isDevEnv();

    Path getGameDir();

    Path getConfigDir();
}
