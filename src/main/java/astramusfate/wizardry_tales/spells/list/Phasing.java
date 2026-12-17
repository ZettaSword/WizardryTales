package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.registry.TalesEffects;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.spell.SpellBuff;
import net.minecraft.item.Item;

/** Temporarily lets the caster pass through solid blocks. */
public class Phasing extends SpellBuff {

    public Phasing() {
        super(WizardryTales.MODID, "phasing", 0.0F, 1.0F, 40.0F / 255.0F,
                () -> TalesEffects.phasing);
    }

    @Override
    public boolean applicableForItem(Item item) {
        return item == TalesItems.tales_book || item == TalesItems.tales_scroll;
    }
}
