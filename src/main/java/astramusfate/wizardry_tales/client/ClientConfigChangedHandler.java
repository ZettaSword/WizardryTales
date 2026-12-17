package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Applies client config edits immediately, including the visual-circle toggles. */
public final class ClientConfigChangedHandler {
    @SubscribeEvent
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (WizardryTales.MODID.equals(event.getModID())) {
            ConfigManager.sync(WizardryTales.MODID, Config.Type.INSTANCE);
        }
    }
}
