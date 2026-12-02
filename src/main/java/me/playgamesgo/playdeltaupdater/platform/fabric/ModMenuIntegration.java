package me.playgamesgo.playdeltaupdater.platform.fabric;

//? if fabric {

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.playgamesgo.playdeltaupdater.client.screen.PduConfigScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return PduConfigScreen::new;
    }
}
//?}
