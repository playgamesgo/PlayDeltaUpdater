package me.playgamesgo.playdeltaupdater.client;

import com.google.gson.reflect.TypeToken;
import lombok.experimental.UtilityClass;
import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.core.Json;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@UtilityClass
public class Texts {
    private final String PREFIX = PlayDeltaUpdater.MOD_ID + ".";
    private final Map<String, String> FALLBACK = load();

    public MutableComponent tr(String key, Object... args) {
        String full = PREFIX + key;
        return Component.translatableWithFallback(full, FALLBACK.getOrDefault(full, full), args);
    }

    private Map<String, String> load() {
        String path = "/assets/" + PlayDeltaUpdater.MOD_ID + "/lang/en_us.json";
        try (InputStream in = Texts.class.getResourceAsStream(path)) {
            if (in == null) return Map.of();
            return Json.GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {
            }.getType());
        } catch (Exception e) {
            PlayDeltaUpdater.LOGGER.warn("Could not read fallback language file", e);
            return Map.of();
        }
    }
}
