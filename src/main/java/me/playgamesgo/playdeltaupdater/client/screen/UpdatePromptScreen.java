package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import me.playgamesgo.playdeltaupdater.core.model.VersionEntry;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

public final class UpdatePromptScreen extends PduScreen {
    private final RepoIndex index = UpdateManager.getIndex();
    private List<FormattedCharSequence> changelog = List.of();

    public UpdatePromptScreen() {
        super(Texts.tr("prompt.title"));
    }

    @Override
    protected void init() {
        int y = footerY();
        button(Texts.tr("prompt.update"), this.width / 2 - 154, y, 150, b -> ScreenRouter.open(new DownloadScreen()));
        button(CommonComponents.GUI_CANCEL, this.width / 2 + 4, y, 150, b -> ScreenRouter.openTitle());

        List<FormattedCharSequence> lines = new ArrayList<>();
        int wrap = Math.min(360, this.width - 40);
        for (VersionEntry entry : index.newerThan(UpdateManager.getCurrentVersion())) {
            lines.addAll(this.font.split(Component.literal(versionLabel(entry)).withStyle(s -> s.withBold(true)), wrap));
            String text = entry.getChangelog();
            if (text != null && !text.isBlank()) {
                for (String part : text.split("\n")) {
                    lines.addAll(this.font.split(Component.literal(part), wrap));
                }
            }
        }
        changelog = lines;
    }

    private static String versionLabel(VersionEntry entry) {
        return entry.getName() == null || entry.getName().isBlank()
                ? "v" + entry.getVersion()
                : "v" + entry.getVersion() + " – " + entry.getName();
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        draw.centered(this.title, cx, 20, Draw.WHITE);
        String latestName = index.find(index.getLatest()) == null ? "" : versionLabel(index.find(index.getLatest()));
        draw.centered(Texts.tr("prompt.versions", "v" + UpdateManager.getCurrentVersion(),
                latestName.isEmpty() ? "v" + index.getLatest() : latestName), cx, 36, Draw.GRAY);

        int top = 56;
        int bottom = footerY() - 8;
        int maxLines = Math.max(0, (bottom - top) / (this.font.lineHeight + 2));
        int left = cx - Math.min(360, this.width - 40) / 2;
        int y = top;
        for (int i = 0; i < changelog.size() && i < maxLines; i++) {
            boolean truncated = i == maxLines - 1 && changelog.size() > maxLines;
            if (truncated) {
                draw.text("…", left, y, Draw.GRAY);
            } else {
                draw.text(changelog.get(i), left, y, Draw.WHITE);
            }
            y += this.font.lineHeight + 2;
        }
    }

    @Override
    public void onClose() {
        ScreenRouter.openTitle();
    }
}
