package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.entity.construct.EntityMagicCircle;
import astramusfate.wizardry_tales.events.SpellCreation;
import astramusfate.wizardry_tales.suppression.ChantingSuppression;
import com.google.common.collect.Lists;
import electroblob.wizardry.util.AllyDesignationSystem;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.NBTExtras;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.network.ByteBufUtils;

import javax.annotation.Nonnull;
import java.util.List;

public abstract class EntityCircleWords extends EntityMagicCircle {
    public List<String> words = Lists.newArrayList();
    public int amount = -1;
    /** Only the player who created this shape may be its activation target. */
    public boolean sealOwner;
    private boolean suppressedThisTick;


    public EntityCircleWords(World world) {
        super(world);
        setChantingVisual(true);
    }

    public EntityCircleWords(World world, List<String> words) {
        super(world);
        setChantingVisual(true);
        setWords(words);
    }

    public void setWords(List<String> words) {
        this.words = words;
        this.amount = words.size() - 1;
    }

    public void setSealOwner(boolean sealOwner) {
        this.sealOwner = sealOwner;
    }

    @Override
    public void onUpdate() {
        suppressedThisTick = shouldSuspendForSilence();
        // A field pauses construct lifetime as well as its actions so it can
        // resume after suppression ends instead of expiring while inactive.
        if (suppressedThisTick && lifetime > 0) lifetime++;
        super.onUpdate();
    }

    protected boolean isSuppressedBySilence() {
        return suppressedThisTick;
    }

    private boolean shouldSuspendForSilence() {
        boolean array = containsShape("array");
        boolean sigil = containsShape("sigil");
        return ChantingSuppression.suppressesPersistentConstruct(world, getCaster(), getPosition(), array, sigil);
    }

    private boolean containsShape(String shape) {
        if (words == null) return false;
        for (int i = 0; i + 1 < words.size(); i++) {
            if ("shape".equalsIgnoreCase(words.get(i)) && shape.equalsIgnoreCase(words.get(i + 1))) return true;
        }
        return false;
    }

    protected boolean canBeActivatedBy(Entity target) {
        // The normal construct target check excludes its caster when ownership
        // is enabled. Owner-sealed shapes intentionally make the caster their
        // sole valid activation target.
        return sealOwner ? target == getCaster() : permitsTargetForCommand(target);
    }

    /** Includes allied living targets only when the stored chant explicitly selects allies. */
    protected boolean permitsTargetForCommand(Entity target) {
        if (isValidTarget(target)) return true;
        if (!(target instanceof EntityLivingBase) || getCaster() == null || !selectsAllies()) return false;
        return AllyDesignationSystem.isAllied(getCaster(), (EntityLivingBase) target);
    }

    private boolean selectsAllies() {
        if (words == null) return false;
        for (int i = 0; i + 1 < words.size(); i++) {
            String word = words.get(i);
            String next = words.get(i + 1);
            if (("filter".equalsIgnoreCase(word) || "if".equalsIgnoreCase(word))
                    && ("ally".equalsIgnoreCase(next) || "allies".equalsIgnoreCase(next))) return true;
        }
        return false;
    }

    /**
     * Returns entities in the circle's normal trigger radius and, for a sealed
     * circle, explicitly includes its owner when standing on the circle. The
     * normal radius helper uses a 3D distance from the circle's base, which can
     * exclude a player standing one block above a small ground sigil.
     */
    protected List<EntityLivingBase> getActivationTargets() {
        double radius = Math.max(0.5D, width / 2.0D);
        List<EntityLivingBase> targets = EntityUtils.getLivingWithinRadius(radius, posX, posY, posZ, world);
        if (!sealOwner) return targets;

        EntityLivingBase owner = getCaster();
        if (owner == null || owner.isDead || Math.abs(owner.posY - posY) > 2.0D) return targets;

        double horizontalRadius = radius + Math.max(0.0D, owner.width / 2.0D);
        double dx = owner.posX - posX;
        double dz = owner.posZ - posZ;
        if (dx * dx + dz * dz <= horizontalRadius * horizontalRadius && !targets.contains(owner)) {
            targets.add(owner);
        }
        return targets;
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("amount", amount);
        tag.setBoolean("sealOwner", sealOwner);
        NBTExtras.storeTagSafely(tag, "words", NBTExtras.listToNBT(words, NBTTagString::new));
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.amount = tag.getInteger("amount");
        this.sealOwner = tag.getBoolean("sealOwner");
        this.words = (List<String>) NBTExtras.NBTToList(tag.getTagList("words", Constants.NBT.TAG_STRING),
                NBTTagString::getString);
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeInt(amount);
        for (String word : words) {
            ByteBufUtils.writeUTF8String(data, word);
        }
        data.writeBoolean(sealOwner);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        amount = data.readInt();
        if (amount > -1) {
            // amount stores the final index (words.size() - 1), so include it
            // when reading. Leaving the last token unread corrupts any child
            // entity's spawn data after the word list.
            for (int i = 0; i <= amount; i++) {
                words.add(i, ByteBufUtils.readUTF8String(data));
            }
        }
        sealOwner = data.readBoolean();
    }
}
