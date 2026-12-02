package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.client.Texts;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Supplier;

public final class ErrorScreen extends PduScreen {
    private final Component detail;
    private final Supplier<Screen> retry;

    public ErrorScreen(Component title, Component detail, Supplier<Screen> retry) {
        super(title);
        this.detail = detail;
        this.retry = retry;
    }

    @Override
    protected void init() {
        int y = footerY();
        button(Texts.tr("error.retry"), this.width / 2 - 154, y, 150, b -> ScreenRouter.open(retry.get()));
        button(Texts.tr("error.back"), this.width / 2 + 4, y, 150, b -> ScreenRouter.openTitle());
    }

    @Override
    protected void drawContents(Draw draw) {
        int cx = this.width / 2;
        draw.centered(this.title, cx, this.height / 2 - 30, Draw.RED);
        draw.wrappedCentered(detail, cx, this.height / 2 - 10, Math.min(360, this.width - 40), 5, Draw.GRAY);
    }

    @Override
    public void onClose() {
        ScreenRouter.openTitle();
    }
}
