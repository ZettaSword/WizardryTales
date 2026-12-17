package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.items.TalesArtefact;
import astramusfate.wizardry_tales.registry.TalesTabs;
import electroblob.wizardry.item.ItemArtefact;
import net.minecraft.item.EnumRarity;

public class RingOfCondensing extends TalesArtefact {

    public RingOfCondensing() {
        super("ring_of_condensing", EnumRarity.RARE, ItemArtefact.Type.RING);
    }

    /**
     * Returns the multiplier to apply to mana regeneration when this ring is equipped.
     * This ring doubles mana regeneration speed.
     *
     * @return The regeneration multiplier (2.0 for double speed)
     */
    public static double getRegenerationMultiplier() {
        return 2.0;
    }
}
