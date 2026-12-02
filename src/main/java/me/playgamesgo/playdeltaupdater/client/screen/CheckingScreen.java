package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.client.Texts;
import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.client.UpdateManager.Status;
import net.minecraft.network.chat.CommonComponents;

public final class CheckingScreen extends PduScreen {
    public CheckingScreen() {
        super(Texts.tr("checking.title"));
    }

    @Override
    protected void init() {
        button(CommonComponents.GUI_CANCEL, this.width / 2 - 75, footerY(), 150, b -> ScreenRouter.openTitle());
    }

    @Override
    public void tick() {
        Status status = UpdateManager.getStatus();
        if (status == Status.AVAILABLE) {
            ScreenRouter.open(new UpdatePromptScreen());
        } else if (status != Status.CHECKING || UpdateManager.checkTimedOut()) {
            ScreenRouter.openTitle();
        }
    }

    @Override
    protected void drawContents(Draw draw) {
        String dots = ".".repeat((int) (System.currentTimeMillis() / 400 % 4));
        draw.centered(Texts.tr("checking.message").append(dots), this.width / 2, this.height / 2 - 4, Draw.WHITE);
    }

    @Override
    public void onClose() {
        ScreenRouter.openTitle();
    }
}
