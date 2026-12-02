package me.playgamesgo.playdeltaupdater.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class VersionEntry {
    private int version;
    private String name;
    private String changelog;
    private String date;
    private String patch;
    private String patchSha256;
    private long patchSize;
    private long objectsSize;
}
