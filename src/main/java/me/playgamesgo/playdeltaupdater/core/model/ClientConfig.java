package me.playgamesgo.playdeltaupdater.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class ClientConfig {
    public static final String FILE_NAME = "playdeltaupdater.json";

    private String url;
    private int baselineVersion;
    @Builder.Default
    private int checkTimeoutSeconds = 5;
}
