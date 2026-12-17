package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.items.SimpleCastingDevice;
import astramusfate.wizardry_tales.registry.TalesTabs;
import baubles.api.BaubleType;
import baubles.api.IBauble;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.WandHelper;
import net.minecraft.item.ItemStack;

/**
 * Wearable spellcasting device that can be infused in the Arcane Workbench.
 */
public class InfusableArtefact extends SimpleCastingDevice implements IBauble {

    private final BaubleType type;

    public InfusableArtefact(String name, BaubleType type) {
        super(Tier.ADVANCED, Element.MAGIC, name);
        setUnlocalizedName("wizardry_tales:" + name);
        this.type = type;
        setCreativeTab(TalesTabs.Chants);
        setMaxStackSize(1);
        setMaxDamage(Tier.ADVANCED.maxCharge / 3);
    }

    @Override
    public int getSpellSlotCount(ItemStack stack) {
        return 1 + WandHelper.getUpgradeLevel(stack, WizardryItems.attunement_upgrade);
    }

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return type;
    }
}
