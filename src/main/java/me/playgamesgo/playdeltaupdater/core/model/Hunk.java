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
public final class Hunk {
    private int pos;
    private int lead;
    private int trail;
    private List<String> src;
    private List<String> dst;
}
