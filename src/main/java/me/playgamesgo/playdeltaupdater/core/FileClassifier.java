package me.playgamesgo.playdeltaupdater.core;

import me.playgamesgo.playdeltaupdater.core.model.PatchOp.FileType;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

public final class FileClassifier {
    public static final Set<String> TEXT_EXTENSIONS = Set.of(
            "json", "json5", "jsonc", "toml", "cfg", "conf", "properties", "ini", "txt", "md",
            "js", "ts", "zs", "snbt", "yml", "yaml", "mcmeta", "lang", "csv", "xml", "mcfunction"
    );

    public static final long MAX_TEXT_SIZE = 4L * 1024 * 1024;

    @SuppressWarnings("unused")
    public static FileType classify(String path, byte[] content) {
        if (content.length > MAX_TEXT_SIZE) return FileType.BLOB;
        String name = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1);
        if (!TEXT_EXTENSIONS.contains(ext)) return FileType.BLOB;
        return isUtf8Text(content) ? FileType.TEXT : FileType.BLOB;
    }

    public static boolean isUtf8Text(byte[] content) {
        for (byte b : content) if (b == 0) return false;
        try {
            StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }
}
