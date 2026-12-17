package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import astramusfate.wizardry_tales.items.TalesArtefact;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.item.ItemArtefact;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;

public class RingOfExtraction extends TalesArtefact {

    public RingOfExtraction() {
        super("ring_of_extraction", EnumRarity.UNCOMMON, ItemArtefact.Type.RING);
    }

    /**
     * Returns the amount of mana to grant per kill when this ring is equipped.
     *
     * @return The mana amount to grant (5.0 mana per kill)
     */
    public static double getManaPerKill() {
        return 5.0;
    }
}
