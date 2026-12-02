package me.playgamesgo.playdeltaupdater.tool;

import lombok.RequiredArgsConstructor;
import me.playgamesgo.playdeltaupdater.core.TextDiff;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.OpKind;
import me.playgamesgo.playdeltaupdater.tool.Workspace.IndexEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@RequiredArgsConstructor
public final class Differ {
    private final Workspace workspace;

    public List<PatchOp> diff(Map<String, Scanner.ScannedFile> scan) throws IOException {
        Map<String, IndexEntry> old = workspace.getIndex();
        TreeSet<String> paths = new TreeSet<>(old.keySet());
        paths.addAll(scan.keySet());

        List<PatchOp> ops = new ArrayList<>();
        for (String path : paths) {
            IndexEntry before = old.get(path);
            Scanner.ScannedFile after = scan.get(path);
            if (before != null && after != null && before.getHash().equals(after.hash())) continue;

            if (before == null) {
                ops.add(PatchOp.builder().kind(OpKind.ADD).path(path).type(after.type())
                        .newHash(after.hash()).size(after.size()).build());
            } else if (after == null) {
                ops.add(PatchOp.builder().kind(OpKind.DELETE).path(path).type(before.getType())
                        .oldHash(before.getHash()).build());
            } else {
                PatchOp.PatchOpBuilder op = PatchOp.builder().path(path).type(after.type())
                        .oldHash(before.getHash()).newHash(after.hash()).size(after.size());
                String oldText = before.getType() == FileType.TEXT && after.type() == FileType.TEXT
                        ? workspace.storedText(before.getHash()) : null;
                if (oldText != null) {
                    String newText = Files.readString(workspace.getPackDir().resolve(path), StandardCharsets.UTF_8);
                    op.kind(OpKind.MODIFY_TEXT).hunks(TextDiff.diff(oldText, newText));
                } else {
                    op.kind(OpKind.REPLACE_BLOB);
                }
                ops.add(op.build());
            }
        }
        return ops;
    }
}
