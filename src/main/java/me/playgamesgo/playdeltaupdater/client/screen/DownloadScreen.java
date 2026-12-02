package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.client.UpdateSession;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public final class DownloadScreen extends PduScreen {
    private final UpdateSession session = new UpdateSession(
            UpdateManager.remote(), UpdateManager.getIndex(), UpdateManager.getCurrentVersion(),
            UpdateManager.gameDir(), UpdateManager.stagingDir());
    private Thread worker;
    private volatile boolean cancelled;

    public DownloadScreen() {
        super(Texts.tr("download.title"));
    }

    @Override
    protected void init() {
        button(CommonComponents.GUI_CANCEL, this.width / 2 - 75, footerY(), 150, b -> {
            cancelled = true;
            if (worker != null) worker.interrupt();
            ScreenRouter.openTitle();
        });
        if (worker == null) {
            worker = new Thread(this::work, "PlayDeltaUpdater download");
            worker.setDaemon(true);
            worker.start();
        }
    }

    private void work() {
        try {
            session.run();
            if (cancelled) return;
            Minecraft.getInstance().execute(() -> {
                if (cancelled) return;
                if (session.conflicts().isEmpty()) {
                    RestartRequiredScreen.stageAndOpen(session, UpdateSession.defaultChoices(session.conflicts()));
                } else {
                    ScreenRouter.open(new ConflictScreen(session));
                }
            });
        } catch (Exception e) {
            if (cancelled) return;
            PlayDeltaUpdater.LOGGER.error("Update download failed", e);
            Minecraft.getInstance().execute(() -> ScreenRouter.open(new ErrorScreen(
                    Texts.tr("error.download"), Component.literal(String.valueOf(e.getMessage())), DownloadScreen::new)));
        }
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        draw.centered(this.title, cx, cy - 40, Draw.WHITE);

        Component phase;
        double progress;
        String detail;
        switch (session.getPhase()) {
            case PATCHES -> {
                phase = Texts.tr("download.patches");
                progress = fraction(session.getDoneFiles(), session.getTotalFiles());
                detail = session.getDoneFiles() + " / " + session.getTotalFiles();
            }
            case RESOLVING -> {
                phase = Texts.tr("download.resolving");
                progress = 0;
                detail = "";
            }
            default -> {
                phase = Texts.tr("download.files");
                progress = session.getTotalBytes() > 0
                        ? (double) session.getDoneBytes() / session.getTotalBytes()
                        : fraction(session.getDoneFiles(), session.getTotalFiles());
                detail = session.getDoneFiles() + " / " + session.getTotalFiles() + "  ·  "
                        + mb(session.getDoneBytes()) + " / " + mb(session.getTotalBytes());
            }
        }
        draw.centered(phase, cx, cy - 20, Draw.GRAY);
        int barWidth = Math.min(300, this.width - 40);
        draw.progressBar(cx - barWidth / 2, cy - 5, barWidth, 10, progress);
        draw.centered(Component.literal(detail), cx, cy + 12, Draw.GRAY);
    }

    private static double fraction(int done, int total) {
        return total == 0 ? 1 : (double) done / total;
    }

    private static String mb(long bytes) {
        return String.format(Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024.0);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
