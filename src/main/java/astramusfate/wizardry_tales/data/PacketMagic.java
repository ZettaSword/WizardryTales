package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.data.packets.*;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import astramusfate.wizardry_tales.WizardryTales;

public class PacketMagic {
    private static short id;
    public static final SimpleNetworkWrapper net = NetworkRegistry.INSTANCE.newSimpleChannel(WizardryTales.MODID);

    public static void init() {
        registerMessage(PacketSoulMana.PacketHandler.class, PacketSoulMana.class);
        registerMessage(PacketSoulMaxMana.PacketHandler.class, PacketSoulMaxMana.class);
        registerMessage(PacketCastingRing.PacketHandler.class, PacketCastingRing.class);
        registerMessage(PacketCastingRingCooldown.PacketHandler.class, PacketCastingRingCooldown.class);
        registerMessage(PacketAbilityMode.PacketHandler.class, PacketAbilityMode.class);
        registerMessage(PacketIncantate.PacketHandler.class, PacketIncantate.class);
        registerMessage(PacketSyncLearning.PacketHandler.class, PacketSyncLearning.class);
        registerMessage(PacketLearnSpell.PacketHandler.class, PacketLearnSpell.class);
        registerMessage(PacketSyncMode.PacketHandler.class, PacketSyncMode.class);
        registerMessage(PacketSyncRace.PacketHandler.class, PacketSyncRace.class);
        registerMessage(PacketRacialAbility.Handler.class, PacketRacialAbility.class, true);
        registerMessage(PacketChangeBlockBiome.PacketHandler.class, PacketChangeBlockBiome.class);

        registerMessage(PacketSyncStat.PacketHandler.class, PacketSyncStat.class);
        registerMessage(PacketSyncStatToServer.PacketHandler.class, PacketSyncStatToServer.class);
        registerMessage(PacketDisguise.Handler.class, PacketDisguise.class, false);
        registerMessage(PacketLavaLureRune.Handler.class, PacketLavaLureRune.class, false);
        registerMessage(PacketDimensionTransition.Handler.class, PacketDimensionTransition.class, false);
        registerMessage(PacketSenseMarkers.Handler.class, PacketSenseMarkers.class, false);
        registerMessage(PacketTransform.Handler.class, PacketTransform.class, false);
        registerMessage(PacketSyncChantingCodex.Handler.class, PacketSyncChantingCodex.class, false);
        registerMessage(PacketSkillTreeAction.Handler.class, PacketSkillTreeAction.class, true);
        registerMessage(PacketSetChantKeyword.Handler.class, PacketSetChantKeyword.class, true);
        registerMessage(PacketSyncChantKeyword.Handler.class, PacketSyncChantKeyword.class, false);
        registerMessage(PacketMute.Handler.class, PacketMute.class, false);
        registerMessage(PacketChantEntityTheme.Handler.class, PacketChantEntityTheme.class, false);
        registerMessage(PacketSyncMagicLoad.Handler.class, PacketSyncMagicLoad.class, false);
        registerMessage(PacketOpenTelepathy.Handler.class, PacketOpenTelepathy.class, false);
        registerMessage(PacketFrostCoating.Handler.class, PacketFrostCoating.class, false);
        registerMessage(PacketFrostBlockStateSyncRequest.Handler.class, PacketFrostBlockStateSyncRequest.class, true);
        registerMessage(PacketFrostBlockStateSync.Handler.class, PacketFrostBlockStateSync.class, false);
        registerMessage(PacketChantVisual.Handler.class, PacketChantVisual.class, false);
        registerMessage(PacketTelekinesisControl.Handler.class, PacketTelekinesisControl.class, true);
        registerMessage(PacketTelekinesisState.Handler.class, PacketTelekinesisState.class, false);
        registerMessage(PacketVoiceChantState.Handler.class, PacketVoiceChantState.class, true);
        registerMessage(PacketVoiceChantSync.Handler.class, PacketVoiceChantSync.class, false);
        registerMessage(PacketBeamState.Handler.class, PacketBeamState.class, false);
        registerMessage(PacketCancelActiveChant.Handler.class, PacketCancelActiveChant.class, true);
        registerMessage(PacketPortalViewChunks.Handler.class, PacketPortalViewChunks.class, true);
        registerMessage(PacketPortalViewChunkData.Handler.class, PacketPortalViewChunkData.class, false);
        registerMessage(PacketPortalViewBlockUpdate.Handler.class, PacketPortalViewBlockUpdate.class, false);
        registerMessage(PacketPortalViewEntitySync.Handler.class, PacketPortalViewEntitySync.class, false);
        registerMessage(PacketPortalViewState.Handler.class, PacketPortalViewState.class, false);
        registerMessage(PacketMagicalFlightInput.Handler.class, PacketMagicalFlightInput.class, true);
        registerMessage(PacketMagicalFlightState.Handler.class, PacketMagicalFlightState.class, false);
        registerMessage(PacketSleepState.Handler.class, PacketSleepState.class, false);
        registerMessage(PacketBlendInState.Handler.class, PacketBlendInState.class, false);
        registerMessage(PacketChantColor.Handler.class, PacketChantColor.class, true);
    }

    /*
        public static void regServer(){
          //  runes.registerMessage(AmuletActivity.AmuletsActivityHandler.class, AmuletActivity.class, id++, Side.SERVER);
          //  runes.registerMessage(MeditationStart.MeditationHandler.class, MeditationStart.class, id++, Side.SERVER);
        }

        public static void regClient(){
           // runes.registerMessage(SoulUpdate.SoulUpdateHandler.class, SoulUpdate.class, id++, Side.CLIENT);
        }
    */
    private static <REQ extends IMessage, REPLY extends IMessage> void registerMessage(
            Class<? extends IMessageHandler<REQ, REPLY>> packet, Class<REQ> message) {
        net.registerMessage(packet, message, id, Side.CLIENT);
        net.registerMessage(packet, message, id, Side.SERVER);
        id++;
    }

    private static <REQ extends IMessage, REPLY extends IMessage> void registerMessage(
            Class<? extends IMessageHandler<REQ, REPLY>> packet, Class<REQ> message, boolean isServer) {
        net.registerMessage(packet, message, id, isServer ? Side.SERVER : Side.CLIENT);
        id++;
    }
}
