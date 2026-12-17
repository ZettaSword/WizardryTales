package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.events.SpellCreation;
import electroblob.wizardry.constants.Element;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nonnull;

/** Repeats a block-targeted zone chant at its original target. */
public class EntityZoneArray extends EntityCircleWords {
    private int centerX;
    private int centerY;
    private int centerZ;
    private int radius = 2;
    private int intervalTicks = 5;
    private int ticksUntilCast;
    private boolean visualsEnabled = true;

    public EntityZoneArray(World world) {
        super(world);
        this.noClip = true;
    }

    public void configure(EntityLivingBase caster, BlockPos center, int radius, int intervalTicks,
                          int lifetimeTicks, boolean visualsEnabled, Element circleElement,
                          java.util.List<String> chantWords) {
        centerX = center.getX();
        centerY = center.getY();
        centerZ = center.getZ();
        this.radius = Math.max(1, Math.min(16, radius));
        this.intervalTicks = Math.max(1, intervalTicks);
        this.ticksUntilCast = 0;
        this.visualsEnabled = visualsEnabled;
        this.setCaster(caster);
        this.setWords(chantWords);
        this.setLifetime(lifetimeTicks);
        this.setLocation(circleElement == Element.MAGIC ? "construct" : circleElement.func_176610_l());
        this.setSizeMultiplier(this.radius * 2.0F);
        this.setPosition(centerX + 0.5D, centerY + 1.01D, centerZ + 0.5D);
    }

    public boolean hasVisuals() {
        return visualsEnabled;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.isDead || this.world.isRemote || isSuppressedBySilence()) return;

        if (ticksUntilCast > 0) {
            ticksUntilCast--;
            if (ticksUntilCast > 0) return;
        }

        EntityLivingBase caster = getCaster();
        if (caster == null) {
            ticksUntilCast = 20;
            return;
        }
        if (words == null || words.isEmpty()) {
            setDead();
            return;
        }

        SpellCreation.createZoneArrayPulse(words, caster, new BlockPos(centerX, centerY, centerZ));
        ticksUntilCast = intervalTicks;
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("ZoneCenterX", centerX);
        tag.setInteger("ZoneCenterY", centerY);
        tag.setInteger("ZoneCenterZ", centerZ);
        tag.setInteger("ZoneRadius", radius);
        tag.setInteger("ZoneInterval", intervalTicks);
        tag.setInteger("ZoneTicksUntilCast", ticksUntilCast);
        tag.setBoolean("ZoneVisuals", visualsEnabled);
    }

    @Override
    protected void readEntityFromNBT(@Nonnull NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        centerX = tag.getInteger("ZoneCenterX");
        centerY = tag.getInteger("ZoneCenterY");
        centerZ = tag.getInteger("ZoneCenterZ");
        radius = Math.max(1, Math.min(16, tag.getInteger("ZoneRadius")));
        intervalTicks = Math.max(1, tag.getInteger("ZoneInterval"));
        ticksUntilCast = Math.max(0, tag.getInteger("ZoneTicksUntilCast"));
        visualsEnabled = !tag.hasKey("ZoneVisuals") || tag.getBoolean("ZoneVisuals");
        this.noClip = true;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeInt(centerX);
        buffer.writeInt(centerY);
        buffer.writeInt(centerZ);
        buffer.writeInt(radius);
        buffer.writeInt(intervalTicks);
        buffer.writeBoolean(visualsEnabled);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        centerX = buffer.readInt();
        centerY = buffer.readInt();
        centerZ = buffer.readInt();
        radius = buffer.readInt();
        intervalTicks = buffer.readInt();
        visualsEnabled = buffer.readBoolean();
        this.noClip = true;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }
}
