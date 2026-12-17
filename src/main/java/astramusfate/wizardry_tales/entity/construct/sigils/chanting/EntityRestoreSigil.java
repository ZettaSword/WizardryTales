package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.entity.construct.EntityMagicCircle;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** A rotating vertical circle that remains centered on the caster during Restore. */
public class EntityRestoreSigil extends EntityMagicCircle {

    public EntityRestoreSigil(World world) {
        super(world);
        setChantingVisual(true);
    }

    public void configure(EntityLivingBase caster, String location, int durationTicks) {
        setCaster(caster);
        setLocation(location);
        setLifetime(Math.max(1, durationTicks));
        setSizeMultiplier(2.8F);
        followCaster(caster);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead || world.isRemote) return;

        EntityLivingBase caster = getCaster();
        if (caster == null || caster.isDead || caster.world != world) {
            setDead();
            return;
        }
        followCaster(caster);
    }

    private void followCaster(EntityLivingBase caster) {
        Vec3d look = caster.getLookVec();
        double frontOffset = 1.4D;
        // The player's look vector points behind the rendered model in this
        // view, so use the opposite direction for the visible front side.
        double centerY = caster.posY + caster.height * 0.55D - look.y * frontOffset;
        setPosition(caster.posX - look.x * frontOffset, centerY,
                caster.posZ - look.z * frontOffset);
        setRotation(caster.rotationYaw, 0.0F);
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }
}
