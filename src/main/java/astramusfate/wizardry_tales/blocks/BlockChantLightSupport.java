package astramusfate.wizardry_tales.blocks;

/**
 * Invisible, temporary light source used to extend a single visible Chanting
 * light without rendering extra Wizardry light flares around it.
 */
public final class BlockChantLightSupport extends BlockConjuredAir {
    public BlockChantLightSupport() {
        super();
        setLightLevel(1.0F);
        setLightOpacity(0);
    }
}
