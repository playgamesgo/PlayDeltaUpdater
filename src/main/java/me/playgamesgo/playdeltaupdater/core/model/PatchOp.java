package me.playgamesgo.playdeltaupdater.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class PatchOp {
    private OpKind kind;
    private String path;
    private FileType type;
    private String oldHash;
    private String newHash;
    private long size;
    private List<Hunk> hunks;

    public enum OpKind {ADD, MODIFY_TEXT, REPLACE_BLOB, DELETE}

    public enum FileType {TEXT, BLOB}
}
