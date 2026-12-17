package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.items.TalesArtefact;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.item.ItemArtefact;
import net.minecraft.item.EnumRarity;

public class RingOfPerfectionist extends TalesArtefact {

    public RingOfPerfectionist() {
        super("ring_of_perfectionist", EnumRarity.RARE, ItemArtefact.Type.RING);
    }

    /**
     * Returns the percentage of mana cost to refund when this ring is equipped.
     *
     * @return The refund percentage (0.1 for 10%)
     */
    public static double getRefundPercentage() {
        return 0.1;
    }
}
