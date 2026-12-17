package astramusfate.wizardry_tales.entity.familiar;

import net.minecraft.world.World;

public class EntityFamiliarSlime extends EntityTalesFamiliar {

    public float prevSquishFactor;
    public float squishFactor;

    public EntityFamiliarSlime(World world) {
        super(world);
        setSize(0.6F, 0.6F);
    }

    public int getSlimeSize() {
        return 1;
    }

    @Override
    public void onLivingUpdate() {
        this.prevSquishFactor = this.squishFactor;
        if (onGround && !isSitting()) {
            this.squishFactor = 0.5F;
            if (!world.isRemote && ticksExisted % 20 == 0) {
                motionY = 0.35D;
                isAirBorne = true;
            }
        } else {
            this.squishFactor *= 0.6F;
        }
        super.onLivingUpdate();
    }
}
