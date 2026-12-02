package me.playgamesgo.playdeltaupdater.core.plan;

import lombok.RequiredArgsConstructor;
import me.playgamesgo.playdeltaupdater.core.FileClassifier;
import me.playgamesgo.playdeltaupdater.core.Hashing;
import me.playgamesgo.playdeltaupdater.core.RepoPaths;
import me.playgamesgo.playdeltaupdater.core.TextDiff;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;
import me.playgamesgo.playdeltaupdater.core.plan.Resolution.ConflictReason;
import me.playgamesgo.playdeltaupdater.core.plan.Resolution.Kind;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
public final class ChangeResolver {
    private final Path gameDir;

    public List<Resolution> resolveAll(List<PlannedChange> changes) throws IOException {
        List<Resolution> result = new ArrayList<>();
        for (PlannedChange change : changes) result.add(resolve(change));
        return result;
    }

    public Resolution resolve(PlannedChange change) throws IOException {
        Path file = RepoPaths.resolveSafe(gameDir, change.getPath());
        String local = Hashing.sha256OrNull(file);
        Resolution.ResolutionBuilder r = Resolution.builder().change(change).localHash(local);

        if (Objects.equals(local, change.getFinalHash())) return r.kind(Kind.NOOP).build();

        boolean untouched = Objects.equals(local, change.getExpectedOldHash());
        if (untouched) {
            if (change.isDeletion()) return r.kind(Kind.DELETE).build();

            String merged = tryMerge(change, file, local);
            if (merged != null && Hashing.sha256(merged.getBytes(StandardCharsets.UTF_8)).equals(change.getFinalHash())) {
                return r.kind(Kind.APPLY_MERGED).mergedText(merged).build();
            }

            return r.kind(Kind.APPLY_REMOTE).build();
        }

        if (change.isDeletion()) return r.kind(Kind.CONFLICT).reason(ConflictReason.DELETED_REMOTELY).build();
        if (local == null) return r.kind(Kind.CONFLICT).reason(ConflictReason.DELETED_LOCALLY).build();
        if (change.getExpectedOldHash() == null) return r.kind(Kind.CONFLICT).reason(ConflictReason.ALREADY_EXISTS).build();
        if (change.getType() == FileType.TEXT) {
            String merged = tryMerge(change, file, local);
            if (merged != null) return r.kind(Kind.APPLY_MERGED).mergedText(merged).build();
            return r.kind(Kind.CONFLICT).reason(ConflictReason.TEXT_MERGE_FAILED).build();
        }
        return r.kind(Kind.CONFLICT).reason(ConflictReason.BLOB_MODIFIED).build();
    }

    private String tryMerge(PlannedChange change, Path file, String localHash) throws IOException {
        if (change.getType() != FileType.TEXT || change.getHunkChain() == null || localHash == null) return null;
        byte[] bytes = Files.readAllBytes(file);
        if (!FileClassifier.isUtf8Text(bytes)) return null;
        return TextDiff.applyChain(new String(bytes, StandardCharsets.UTF_8), change.getHunkChain());
    }
}
