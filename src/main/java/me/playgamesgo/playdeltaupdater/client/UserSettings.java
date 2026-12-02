package me.playgamesgo.playdeltaupdater.client;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public final class UserSettings {
    public static final String FILE_NAME = "user.json";

    private boolean ignoreUpdates;
}
