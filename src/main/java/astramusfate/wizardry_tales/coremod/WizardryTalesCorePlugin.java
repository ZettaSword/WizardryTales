package astramusfate.wizardry_tales.coremod;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

@IFMLLoadingPlugin.Name("WizardryTalesCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("astramusfate.wizardry_tales.coremod")
public final class WizardryTalesCorePlugin implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[]{PotionParticleTransformer.class.getName(), FireBlockTransformer.class.getName(),
                FluidBucketTransformer.class.getName(), WorldBlockRemovalTransformer.class.getName(),
                ChunkBlockRemovalTransformer.class.getName(), EntityRemovalTransformer.class.getName(),
                PhasingFlightTransformer.class.getName(), PhasingCameraTransformer.class.getName(),
                PhasingSpectatorTerrainTransformer.class.getName(),
                MuteSoundTransformer.class.getName(),
                FrostSlipperinessTransformer.class.getName(), FrostBlastResistanceTransformer.class.getName(),
                VoiceChantModelTransformer.class.getName(), PortalRespawnScreenTransformer.class.getName()};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
