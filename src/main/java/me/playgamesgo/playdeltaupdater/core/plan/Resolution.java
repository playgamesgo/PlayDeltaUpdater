package me.playgamesgo.playdeltaupdater.core.plan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class Resolution {
    private PlannedChange change;
    private Kind kind;
    private String localHash;
    private String mergedText;
    private ConflictReason reason;

    public enum Kind {
        NOOP,
        APPLY_REMOTE,
        APPLY_MERGED,
        DELETE,
        CONFLICT
    }

    public enum ConflictReason {
        TEXT_MERGE_FAILED,
        BLOB_MODIFIED,
        DELETED_REMOTELY,
        DELETED_LOCALLY,
        ALREADY_EXISTS
    }

    public boolean needsObject() {
        return change.getFinalHash() != null && (kind == Kind.APPLY_REMOTE || kind == Kind.CONFLICT);
    }
}
