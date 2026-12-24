package astramusfate.wizardry_tales;

import astramusfate.wizardry_tales.api.Librarian;
import astramusfate.wizardry_tales.api.wizardry.TalesArtemis;
import astramusfate.wizardry_tales.api.wizardry.TalesVampirism;
import astramusfate.wizardry_tales.compats.BotaniaRecipes;
import astramusfate.wizardry_tales.data.PacketMagic;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.events.RaceStatsListener;
import astramusfate.wizardry_tales.chanting.DisguiseManager;
import astramusfate.wizardry_tales.events.StatsListener;
import astramusfate.wizardry_tales.events.VampirismEvents;
import astramusfate.wizardry_tales.events.VisualEffects;
import astramusfate.wizardry_tales.registry.*;
import astramusfate.wizardry_tales.renderers.RenderTesterPerk;
import astramusfate.wizardry_tales.items.TalesWandUpgrade;
import astramusfate.wizardry_tales.gui.StashGuiHandler;
import astramusfate.wizardry_tales.events.ChantWorldTickHandler;
import astramusfate.wizardry_tales.events.ChantingCodexEvents;
import astramusfate.wizardry_tales.proxy.CommonProxy;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppingEvent;
import org.apache.logging.log4j.Logger;
import software.bernie.geckolib3.GeckoLib;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;

@Mod(modid = WizardryTales.MODID, name = WizardryTales.NAME, version = WizardryTales.VERSION, dependencies = WizardryTales.DEPENDENCIES)
public class WizardryTales {
    public static final String MODID = "wizardry_tales";
    public static final String CONFIG_FILE_NAME = "WizardryTales-2.0+";
    public static final String NAME = "Wizardry Tales";
    public static final String VERSION = "3.1.3";

    public static final String DEPENDENCIES = "required-after:ebwizardry@[4.3.11,);" +
            "required-after:forge@[14.23.5.2847,);" +
            "required-after:baubles@[1.5.2,);" +
            "required-after:geckolib3@[3.0.3,);" +
            "required-after:patchouli@[1.0-23.6,);" +
            "required-after:potioncore@[1.9,);" +
            "after:botania@[r1.10-364,);" +
            "after:player_mana@[1.0.0,);" +
            "required-after:artemislib@[1.0.6,);" +
            "after:vampirism;" +
            "after:rfp2;" +
            "after:realrender;";

    @SidedProxy(clientSide = "astramusfate.wizardry_tales.proxy.ClientProxy",
            serverSide = "astramusfate.wizardry_tales.proxy.CommonProxy")
    public static CommonProxy proxy;

    @Mod.Instance(WizardryTales.MODID)
    public static WizardryTales instance;

    public static boolean hasPlayerMana = false;
    /**
     * Defines if we should hide Lich and others due to first person mods
     **/
    public static boolean shouldHideHead = false;
    public static boolean hasRealRender = false;
    public static boolean hasAncientSpellcraft = false;

    public static Logger log;

    private static void installDefaultConfig(File configFile) {
        if (configFile == null || configFile.exists()) return;

        File parent = configFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            log.warn("Could not create config directory for {}", configFile.getName());
            return;
        }

        try (InputStream defaults = WizardryTales.class.getResourceAsStream("/defaults/WizardryTales-2.0+.cfg")) {
            if (defaults == null) {
                log.warn("Bundled default config is missing; Forge will create {} with built-in defaults.", configFile.getName());
                return;
            }
            Files.copy(defaults, configFile.toPath());
        } catch (IOException e) {
            log.error("Could not install bundled default config {}", configFile.getName(), e);
        }
    }

    public static boolean canCompat(String id) {
        return Loader.isModLoaded(id);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
        net.minecraftforge.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(instance, new StashGuiHandler());
        ChantWorldTickHandler chantWorldTickHandler = new ChantWorldTickHandler();
        FMLCommonHandler.instance().bus().register(chantWorldTickHandler);
        MinecraftForge.EVENT_BUS.register(chantWorldTickHandler);
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.events.PortalCollisionHandler());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.chanting.DefensiveMagicManager());
        MinecraftForge.EVENT_BUS.register(new astramusfate.wizardry_tales.chanting.BarricadeManager());
        astramusfate.wizardry_tales.chanting.SleepManager sleepManager =
                new astramusfate.wizardry_tales.chanting.SleepManager();
        MinecraftForge.EVENT_BUS.register(sleepManager);
        FMLCommonHandler.instance().bus().register(sleepManager);
        astramusfate.wizardry_tales.chanting.BlendInManager blendInManager =
                new astramusfate.wizardry_tales.chanting.BlendInManager();
        MinecraftForge.EVENT_BUS.register(blendInManager);
        FMLCommonHandler.instance().bus().register(blendInManager);
        astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager telekinesisManager =
                new astramusfate.wizardry_tales.chanting.telekinesis.TelekinesisManager();
        MinecraftForge.EVENT_BUS.register(telekinesisManager);
        FMLCommonHandler.instance().bus().register(telekinesisManager);
        astramusfate.wizardry_tales.chanting.beam.ChantBeamManager.register();
        astramusfate.wizardry_tales.chanting.FlyManager flightManager =
                new astramusfate.wizardry_tales.chanting.FlyManager();
        MinecraftForge.EVENT_BUS.register(flightManager);
        FMLCommonHandler.instance().bus().register(flightManager);
        ChantingCodexEvents codexEvents = new ChantingCodexEvents();
        FMLCommonHandler.instance().bus().register(codexEvents);
        MinecraftForge.EVENT_BUS.register(codexEvents);

        log = event.getModLog();
        DisguiseManager.registerLogoutHandler();
        installDefaultConfig(new File(event.getModConfigurationDirectory(), CONFIG_FILE_NAME + ".cfg"));
        ConfigManager.sync(MODID, Config.Type.INSTANCE);
        astramusfate.wizardry_tales.data.packets.PacketPortalViewChunks.registerChunkLoadingCallback();
        FMLCommonHandler.instance().bus().register(
                new astramusfate.wizardry_tales.data.packets.PortalViewChunkLifecycle());

        // Keep the listener registered so changes to the visual-effects config
        // take effect without requiring a restart. Each handler checks its flags.
        MinecraftForge.EVENT_BUS.register(new VisualEffects());
        astramusfate.wizardry_tales.events.ChantSkillTreeEvents skillTreeEvents =
                new astramusfate.wizardry_tales.events.ChantSkillTreeEvents();
        MinecraftForge.EVENT_BUS.register(skillTreeEvents);
        FMLCommonHandler.instance().bus().register(skillTreeEvents);
        astramusfate.wizardry_tales.chanting.FrostCoatingManager frostCoatingManager =
                new astramusfate.wizardry_tales.chanting.FrostCoatingManager();
        MinecraftForge.EVENT_BUS.register(frostCoatingManager);
        FMLCommonHandler.instance().bus().register(frostCoatingManager);

        hasPlayerMana = Loader.isModLoaded("player_mana");

        shouldHideHead = Loader.isModLoaded("rfp2") || Loader.isModLoaded("realrender");
        hasRealRender = Loader.isModLoaded("realrender");
        hasAncientSpellcraft = Loader.isModLoaded("ancientspellcraft");

        TalesLoot.preInit();
        TalesBlocks.registerTileEntities();
        Librarian.preInitBookShelfModelTextures();

        TalesArtemis.init();
        if (TalesArtemis.enabled()) {
            MinecraftForge.EVENT_BUS.register(new RaceStatsListener());
        }

        TalesVampirism.init();
        if (TalesVampirism.enabled()) {
            MinecraftForge.EVENT_BUS.register(new VampirismEvents());
        }

        MinecraftForge.EVENT_BUS.register(new StatsListener());
        astramusfate.wizardry_tales.chanting.voice.VoiceChantServerState.register();


        proxy.registerResourceReloadListeners();
        proxy.registerKeyBindings();
        proxy.registerExtraHandbookContent();

        GeckoLib.initialize();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        TalesMaps.preInit();
        proxy.init(event);
        proxy.registerParticles();

        RenderTesterPerk.updateMap();
        TalesWandUpgrade.init();

        PacketMagic.init();
        TalesRecipes.init();
        Librarian.InitBookshelfItems();

        if (canCompat("botania") && Tales.compat.botania) {
            BotaniaRecipes.init();
        }


        TalesWorldGen.init();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
        proxy.initialiseLayers();
        //ConfigManager.sync(MODID, Config.Type.INSTANCE);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
        astramusfate.wizardry_tales.chanting.ChantPortalManager.registerPendingHandler(event);
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        astramusfate.wizardry_tales.data.packets.PacketPortalViewChunks.serverStopping();
    }

    /**
     * Returns False if we should hide head, returns True if we should NOT hide head, and instead show it.
     **/
    public static boolean isShowingHead() {
        return !WizardryTales.shouldHideHead || Minecraft.getMinecraft().gameSettings.thirdPersonView != 0;
    }
}
