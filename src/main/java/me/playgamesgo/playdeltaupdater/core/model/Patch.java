package me.playgamesgo.playdeltaupdater.core.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public final class Patch {
    private int version;
    private int parent;
    @Builder.Default
    private List<PatchOp> ops = new ArrayList<>();
}
