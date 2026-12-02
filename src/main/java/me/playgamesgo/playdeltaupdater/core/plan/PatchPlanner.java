package me.playgamesgo.playdeltaupdater.core.plan;

import me.playgamesgo.playdeltaupdater.core.model.Patch;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp;
import me.playgamesgo.playdeltaupdater.core.model.PatchOp.OpKind;

import java.util.*;

public final class PatchPlanner {
    public static List<PlannedChange> plan(List<Patch> patches) {
        List<Patch> sorted = new ArrayList<>(patches);
        sorted.sort(Comparator.comparingInt(Patch::getVersion));

        Map<String, PlannedChange> byPath = new TreeMap<>();
        for (Patch patch : sorted) {
            for (PatchOp op : patch.getOps()) {
                PlannedChange change = byPath.get(op.getPath());
                if (change == null) {
                    change = PlannedChange.builder()
                            .path(op.getPath())
                            .expectedOldHash(op.getKind() == OpKind.ADD ? null : op.getOldHash())
                            .hunkChain(new ArrayList<>())
                            .build();
                    byPath.put(op.getPath(), change);
                }
                change.setType(op.getType());
                change.setFinalHash(op.getKind() == OpKind.DELETE ? null : op.getNewHash());
                change.setFinalSize(op.getKind() == OpKind.DELETE ? 0 : op.getSize());
                if (change.getHunkChain() != null) {
                    if (op.getKind() == OpKind.MODIFY_TEXT && op.getHunks() != null) {
                        change.getHunkChain().add(op.getHunks());
                    } else {
                        change.setHunkChain(null);
                    }
                }
            }
        }

        List<PlannedChange> result = new ArrayList<>();
        for (PlannedChange change : byPath.values()) {
            boolean sameAsBefore = change.getExpectedOldHash() == null
                    ? change.getFinalHash() == null
                    : change.getExpectedOldHash().equals(change.getFinalHash());
            if (!sameAsBefore) result.add(change);
        }
        return result;
    }
}
