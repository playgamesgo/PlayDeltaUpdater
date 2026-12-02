package me.playgamesgo.playdeltaupdater.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class RepoIndex {
    public static final int FORMAT_VERSION = 1;

    @Builder.Default
    private int formatVersion = FORMAT_VERSION;
    private String id;
    private String name;
    private int latest;
    @Builder.Default
    private List<VersionEntry> versions = new ArrayList<>();

    public VersionEntry find(int version) {
        for (VersionEntry entry : versions) {
            if (entry.getVersion() == version) return entry;
        }
        return null;
    }

    public List<VersionEntry> newerThan(int current) {
        List<VersionEntry> result = new ArrayList<>();
        for (VersionEntry entry : versions) {
            if (entry.getVersion() > current && entry.getVersion() <= latest) result.add(entry);
        }
        result.sort(Comparator.comparingInt(VersionEntry::getVersion));
        return result;
    }
}
