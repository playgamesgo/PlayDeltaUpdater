package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.core.model.ClientConfig;
import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.core.model.RepoIndex;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class PduConfigScreen extends PduScreen {
    private final Screen parent;

    public PduConfigScreen(Screen parent) {
        super(Texts.tr("config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        button(toggleLabel(), cx - 100, this.height / 2 + 10, 200, b -> {
            UpdateManager.setIgnoreUpdates(!UpdateManager.getSettings().isIgnoreUpdates());
            b.setMessage(toggleLabel());
        });
        button(CommonComponents.GUI_DONE, cx - 100, footerY(), 200, b -> onClose());
    }

    private Component toggleLabel() {
        return UpdateManager.getSettings().isIgnoreUpdates()
                ? Texts.tr("config.updates.ignored")
                : Texts.tr("config.updates.enabled");
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        draw.centered(this.title, cx, 20, Draw.WHITE);

        ClientConfig config = UpdateManager.getConfig();
        RepoIndex index = UpdateManager.getIndex();
        String url = config == null || config.getUrl() == null ? "-" : config.getUrl();
        String latest = index == null ? "?" : "v" + index.getLatest();
        int y = this.height / 2 - 50;
        draw.centered(Texts.tr("config.url", url), cx, y, Draw.GRAY);
        draw.centered(Texts.tr("config.version", "v" + UpdateManager.getCurrentVersion(), latest), cx, y + 12, Draw.GRAY);
        draw.centered(Texts.tr("config.status." + UpdateManager.getStatus().name().toLowerCase(Locale.ROOT)), cx, y + 24, Draw.GRAY);
        if (UpdateManager.getSettings().isIgnoreUpdates()) {
            draw.centered(Texts.tr("config.ignored_hint"), cx, this.height / 2 + 36, Draw.YELLOW);
        }
    }

    @Override
    public void onClose() {
        ScreenRouter.open(parent);
    }
}
