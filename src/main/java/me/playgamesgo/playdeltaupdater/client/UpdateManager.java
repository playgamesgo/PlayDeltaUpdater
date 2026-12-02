package me.playgamesgo.playdeltaupdater.client;

import lombok.Getter;
import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.core.ApplyMain;
import me.playgamesgo.playdeltaupdater.core.Json;
import me.playgamesgo.playdeltaupdater.core.model.ClientConfig;
import me.playgamesgo.playdeltaupdater.core.RemoteSource;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import me.playgamesgo.playdeltaupdater.platform.MultiLoaderUtil;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public final class UpdateManager {
    public enum Status {
        DISABLED,
        NOT_CONFIGURED,
        CHECKING,
        UP_TO_DATE,
        AVAILABLE,
        FAILED,
        RESTART_REQUIRED
    }

    public static final String STATE_DIR = ".playdeltaupdater";

    @Getter
    private static volatile Status status = Status.NOT_CONFIGURED;
    @Getter
    private static volatile RepoIndex index;
    @Getter
    private static volatile String lastError;
    @Getter
    private static ClientConfig config;
    @Getter
    private static UserSettings settings = new UserSettings();
    @Getter
    private static int currentVersion;
    private static long checkStarted;

    public static Path gameDir() {
        return MultiLoaderUtil.INSTANCE.getGameDir();
    }

    public static Path stateDir() {
        return gameDir().resolve(STATE_DIR);
    }

    public static Path stagingDir() {
        return stateDir().resolve("staging");
    }

    public static void init() {
        loadSettings();
        config = Json.readOrNull(MultiLoaderUtil.INSTANCE.getConfigDir().resolve(ClientConfig.FILE_NAME), ClientConfig.class);
        LocalState state = Json.readOrNull(stateDir().resolve(LocalState.FILE_NAME), LocalState.class);
        int baseline = config == null ? 0 : config.getBaselineVersion();
        currentVersion = Math.max(baseline, state == null ? -1 : state.getVersion());

        logPreviousApply();
        if (Files.isRegularFile(stagingDir().resolve(ApplyMain.PLAN_FILE))) {
            PlayDeltaUpdater.LOGGER.warn("A staged update has not been applied yet; a restart is required");
            status = Status.RESTART_REQUIRED;
            return;
        }
        startCheck();
    }

    public static void startCheck() {
        if (settings.isIgnoreUpdates()) {
            status = Status.DISABLED;
            return;
        }
        if (config == null || config.getUrl() == null || config.getUrl().isBlank()) {
            PlayDeltaUpdater.LOGGER.info("No {} found, update checks are off", ClientConfig.FILE_NAME);
            status = Status.NOT_CONFIGURED;
            return;
        }
        status = Status.CHECKING;
        checkStarted = System.currentTimeMillis();
        CompletableFuture.runAsync(() -> {
            try {
                RepoIndex fetched = remote().fetchIndex();
                index = fetched;
                status = fetched.getLatest() > currentVersion ? Status.AVAILABLE : Status.UP_TO_DATE;
                PlayDeltaUpdater.LOGGER.info("Update check: local v{}, remote v{}", currentVersion, fetched.getLatest());
            } catch (Exception e) {
                lastError = e.toString();
                status = Status.FAILED;
                PlayDeltaUpdater.LOGGER.warn("Update check failed: {}", e.toString());
            }
        });
    }

    public static boolean checkTimedOut() {
        int timeout = config == null ? 5 : Math.max(1, config.getCheckTimeoutSeconds());
        return System.currentTimeMillis() - checkStarted > timeout * 1000L;
    }

    public static RemoteSource remote() {
        return new RemoteSource(config.getUrl());
    }

    public static void markRestartRequired() {
        status = Status.RESTART_REQUIRED;
    }

    public static void setIgnoreUpdates(boolean ignore) {
        settings.setIgnoreUpdates(ignore);
        try {
            Json.write(stateDir().resolve(UserSettings.FILE_NAME), settings);
        } catch (IOException e) {
            PlayDeltaUpdater.LOGGER.error("Could not save user settings", e);
        }
        if (status == Status.RESTART_REQUIRED) return;
        if (ignore) {
            status = Status.DISABLED;
        } else if (status == Status.DISABLED) {
            startCheck();
        }
    }

    private static void loadSettings() {
        UserSettings loaded = Json.readOrNull(stateDir().resolve(UserSettings.FILE_NAME), UserSettings.class);
        settings = loaded == null ? new UserSettings() : loaded;
    }

    private static void logPreviousApply() {
        Path result = stateDir().resolve("apply-result.txt");
        if (!Files.isRegularFile(result)) return;
        try {
            String text = Files.readString(result).trim();
            if (text.startsWith("FAILED")) {
                PlayDeltaUpdater.LOGGER.error("Previous update failed to apply: {} (see {}/apply.log)", text, STATE_DIR);
            } else {
                PlayDeltaUpdater.LOGGER.info("Previous update applied: {}", text);
            }
            Files.delete(result);
        } catch (IOException ignored) {
        }
    }
}
