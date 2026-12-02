package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.client.HelperLauncher;
import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.client.UpdateSession;
import me.playgamesgo.playdeltaupdater.core.plan.Resolution;
import net.minecraft.network.chat.Component;

import java.util.Map;

public final class RestartRequiredScreen extends PduScreen {
    public RestartRequiredScreen() {
        super(Texts.tr("restart.title"));
    }

    public static void stageAndOpen(UpdateSession session, Map<Resolution, UpdateSession.Choice> choices) {
        try {
            session.writeStaging(choices);
        } catch (Exception e) {
            PlayDeltaUpdater.LOGGER.error("Could not stage update", e);
            ScreenRouter.open(new ErrorScreen(Texts.tr("error.stage"), Component.literal(String.valueOf(e.getMessage())), DownloadScreen::new));
            return;
        }
        UpdateManager.markRestartRequired();
        ScreenRouter.open(new RestartRequiredScreen());
    }

    @Override
    protected void init() {
        HelperLauncher.launchOnce();
        button(Texts.tr("restart.quit"), this.width / 2 - 100, this.height / 2 + 30, 200,
                b -> this.minecraft.stop());
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        int y = this.height / 2 - 40;
        draw.centered(this.title, cx, y, Draw.WHITE);
        draw.wrappedCentered(Texts.tr("restart.message"), cx, y + 20, Math.min(320, this.width - 40), 4, Draw.GRAY);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void onClose() {

    }
}
