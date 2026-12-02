package me.playgamesgo.playdeltaupdater.client;

import lombok.experimental.UtilityClass;
import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.core.ApplyMain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

@UtilityClass
public class HelperLauncher {
    private boolean launched;

    public synchronized void launchOnce() {
        if (launched) return;
        try {
            Path stateDir = UpdateManager.stateDir();
            Path helperRoot = stateDir.resolve("helper");
            String resource = ApplyMain.class.getName().replace('.', '/') + ".class";
            Path classFile = helperRoot.resolve(resource);
            Files.createDirectories(classFile.getParent());
            try (InputStream in = ApplyMain.class.getResourceAsStream("/" + resource)) {
                if (in == null) throw new IOException("Cannot find " + resource + " in mod jar");
                Files.copy(in, classFile, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.deleteIfExists(stateDir.resolve("apply-result.txt"));

            List<String> command = List.of(
                    javaExecutable(),
                    "-cp", helperRoot.toAbsolutePath().toString(),
                    ApplyMain.class.getName(),
                    UpdateManager.gameDir().toAbsolutePath().toString(),
                    UpdateManager.stagingDir().toAbsolutePath().toString(),
                    Long.toString(ProcessHandle.current().pid()));
            new ProcessBuilder(command)
                    .directory(UpdateManager.gameDir().toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(stateDir.resolve("helper.log").toFile())
                    .start();
            launched = true;
            PlayDeltaUpdater.LOGGER.info("Update helper started; changes will be applied when the game exits");
        } catch (IOException e) {
            PlayDeltaUpdater.LOGGER.error("Failed to start update helper; the update will be retried on next launch", e);
        }
    }

    private String javaExecutable() {
        String current = ProcessHandle.current().info().command().orElse(null);
        if (current != null && Files.isRegularFile(Paths.get(current))) return current;
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        return Paths.get(System.getProperty("java.home"), "bin", windows ? "java.exe" : "java").toString();
    }
}
