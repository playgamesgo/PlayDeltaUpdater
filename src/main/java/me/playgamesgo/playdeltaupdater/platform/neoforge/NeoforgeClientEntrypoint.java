package me.playgamesgo.playdeltaupdater.platform.neoforge;

//? if neoforge {

/*import me.playgamesgo.playdeltaupdater.PlayDeltaUpdater;
import me.playgamesgo.playdeltaupdater.client.screen.PduConfigScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PlayDeltaUpdater.MOD_ID, dist = Dist.CLIENT)
public final class NeoforgeClientEntrypoint {
    public NeoforgeClientEntrypoint(IEventBus modBus, ModContainer container) {
        modBus.addListener(FMLClientSetupEvent.class, event -> PlayDeltaUpdater.onInitializeClient());
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new PduConfigScreen(parent));
    }
}
*///?}
