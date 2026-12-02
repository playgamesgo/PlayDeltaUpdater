package me.playgamesgo.playdeltaupdater.client;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public final class LocalState {
    public static final String FILE_NAME = "state.json";

    private int version = -1;
}
