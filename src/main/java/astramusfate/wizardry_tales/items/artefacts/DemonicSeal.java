package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.items.TalesArtefact;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.item.ItemArtefact;
import net.minecraft.item.EnumRarity;

public class DemonicSeal extends TalesArtefact {

    public DemonicSeal() {
        super("demonic_seal", EnumRarity.EPIC, ItemArtefact.Type.AMULET);
    }

    /**
     * Returns the hunger cost per point of mana when using the Demonic Seal.
     *
     * @return The hunger cost multiplier (2.0 hunger per 1 mana)
     */
    public static float getHungerCostMultiplier() {
        return 2.0f;
    }
}
