package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.items.TalesBauble;
import baubles.api.BaubleType;

/** Strong personal resistance that prevents its wearer from starting chants. */
public final class SilentstonePendant extends TalesBauble {
    public SilentstonePendant() {
        super("silence_pendant", "item.wizardry_tales:silence_pendant.desc");
    }

    @Override
    protected BaubleType type() {
        return BaubleType.AMULET;
    }
}
