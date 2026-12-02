package me.playgamesgo.playdeltaupdater.core.plan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.playgamesgo.playdeltaupdater.core.model.Hunk;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class PlannedChange {
    private String path;
    private FileType type;
    private String expectedOldHash;
    private String finalHash;
    private long finalSize;
    private List<List<Hunk>> hunkChain;

    public boolean isDeletion() {
        return finalHash == null;
    }
}
