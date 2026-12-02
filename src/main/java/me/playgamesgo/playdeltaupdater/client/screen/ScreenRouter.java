package me.playgamesgo.playdeltaupdater.client.screen;

import me.playgamesgo.playdeltaupdater.client.UpdateManager;
import me.playgamesgo.playdeltaupdater.client.UpdateManager.Status;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class ScreenRouter {
    private static boolean titleHandled;

    public static Screen route(Screen requested) {
        if (requested instanceof PduScreen) return requested;
        Status status = UpdateManager.getStatus();

        if (status == Status.RESTART_REQUIRED) return new RestartRequiredScreen();

        if (!titleHandled && requested instanceof TitleScreen) {
            titleHandled = true;
            if (status == Status.CHECKING) return new CheckingScreen();
            if (status == Status.AVAILABLE) return new UpdatePromptScreen();
        }
        return requested;
    }

    public static void open(Screen screen) {
        //? if >=26.2 {
        Minecraft.getInstance().gui.setScreen(screen);
        //?} else {
        /*Minecraft.getInstance().setScreen(screen);
        *///?}
    }

    public static void openTitle() {
        open(new TitleScreen());
    }
}
