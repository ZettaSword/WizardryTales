package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.api.Wizard;
import astramusfate.wizardry_tales.api.classes.IChestManaCollector;
import astramusfate.wizardry_tales.events.SpellCreation;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.util.EntityUtils;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import javax.annotation.Nonnull;

public class EntityCircleAreaOnceCast extends EntityCircleWords implements IChestManaCollector {
    public Predicate<Entity> filter = Objects::nonNull;
    private boolean spellEffectsEnabled = true;
    private Predicate<Entity> condition = Objects::nonNull;

    public EntityCircleAreaOnceCast(World world) {
        super(world);
    }

    public EntityCircleAreaOnceCast(World world, List<String> words) {
        super(world, words);
    }

    public Element getCircleElement() {
        String location = getLocation();
        if (Element.FIRE.func_176610_l().equals(location)) return Element.FIRE;
        if (Element.ICE.func_176610_l().equals(location)) return Element.ICE;
        if (Element.LIGHTNING.func_176610_l().equals(location)) return Element.LIGHTNING;
        if (Element.NECROMANCY.func_176610_l().equals(location)) return Element.NECROMANCY;
        if (Element.HEALING.func_176610_l().equals(location)) return Element.HEALING;
        if (Element.SORCERY.func_176610_l().equals(location)) return Element.SORCERY;
        if (Element.EARTH.func_176610_l().equals(location)) return Element.EARTH;
        return Element.MAGIC;
    }

    public void setSpellEffectsEnabled(boolean enabled) {
        this.spellEffectsEnabled = enabled;
    }

    public boolean hasSpellEffectsEnabled() {
        return spellEffectsEnabled;
    }

    public void setTargetCondition(Predicate<Entity> condition) {
        this.condition = condition == null ? Objects::nonNull : condition;
    }

    /** Counts exactly the living, boat, and dropped-item candidates this area will execute against. */
    public int countEligibleTargets() {
        return countEligibleTargets(Objects::nonNull);
    }

    /** Applies an additional server-side eligibility rule during workload preflight. */
    public int countEligibleTargets(Predicate<Entity> additionalEligibility) {
        return collectTargets(additionalEligibility).size();
    }

    private List<Entity> collectTargets() { return collectTargets(Objects::nonNull); }

    private List<Entity> collectTargets(Predicate<Entity> additionalEligibility) {
        List<Entity> targets = new ArrayList<Entity>();
        double radius = width / 2.0D;
        AxisAlignedBB searchArea = new AxisAlignedBB(this.posX - radius, this.posY - radius,
                this.posZ - radius, this.posX + radius, this.posY + radius, this.posZ + radius);
        if (containsPower("stasis")) {
            // Stasis is an entity-wide movement stop, so query the world's entity
            // index directly instead of limiting it to living mobs and boats.
            for (Entity entity : this.world.getEntitiesWithinAABB(Entity.class, searchArea)) {
                double dx = entity.posX - this.posX;
                double dy = entity.posY - this.posY;
                double dz = entity.posZ - this.posZ;
                if (entity == this || entity.isDead || entity instanceof EntityPlayer
                        || dx * dx + dy * dy + dz * dz > radius * radius) continue;
                if (filter.test(entity) && condition.test(entity) && additionalEligibility.test(entity)) {
                    targets.add(entity);
                }
            }
            return targets;
        }
        targets.addAll(EntityUtils.getLivingWithinRadius(width / 2, this.posX, this.posY,
                this.posZ, this.world));
        for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class, searchArea)) {
            double dx = item.posX - this.posX;
            double dy = item.posY - this.posY;
            double dz = item.posZ - this.posZ;
            if (!item.isDead && !item.getItem().isEmpty() && dx * dx + dy * dy + dz * dz <= radius * radius) {
                targets.add(item);
            }
        }
        // Boats are ordinary area targets, just like living entities and
        // dropped items. Any area power that supports generic entities can act on them.
        for (EntityBoat boat : this.world.getEntitiesWithinAABB(EntityBoat.class, searchArea)) {
            double dx = boat.posX - this.posX;
            double dy = boat.posY - this.posY;
            double dz = boat.posZ - this.posZ;
            if (!boat.isDead && dx * dx + dy * dy + dz * dz <= radius * radius) {
                targets.add(boat);
            }
        }
        boolean disarm = containsPower("disarm");
        if (disarm) {
            for (EntityTNTPrimed tnt : this.world.getEntitiesWithinAABB(EntityTNTPrimed.class, searchArea)) {
                double dx = tnt.posX - this.posX;
                double dy = tnt.posY - this.posY;
                double dz = tnt.posZ - this.posZ;
                if (!tnt.isDead && dx * dx + dy * dy + dz * dz <= radius * radius) targets.add(tnt);
            }
        }
        boolean knockback = containsPower("knockback");
        List<Entity> eligible = new ArrayList<>();
        for (Entity target : targets) {
            // The area is centered on the caster when no explicit point is
            // selected. Use `shape me` for self-knockback instead.
            if (knockback && target == getCaster()) continue;
            if (knockback && target instanceof EntityItem) continue;
            boolean droppedItem = target instanceof EntityItem;
            boolean areaBoat = target instanceof EntityBoat;
            boolean areaTnt = disarm && target instanceof EntityTNTPrimed;
            if ((droppedItem || areaBoat || areaTnt || permitsTargetForCommand(target)) && filter.test(target) && condition.test(target)
                    && additionalEligibility.test(target)) {
                eligible.add(target);
            }
        }
        return eligible;
    }

    private boolean containsPower(String power) {
        if (words == null) return false;
        for (String word : words) {
            if (power.equalsIgnoreCase(word)) return true;
        }
        return false;
    }

    /**
     * The area shape selects targets once. Each selected target must then be
     * executed as an entity spell; leaving the area token in the command makes
     * SpellParams fall back to its default `me` shape and redirects powers such
     * as knockback to the caster.
     */
    private List<String> entityTargetWords() {
        List<String> targetWords = new ArrayList<String>(words);
        for (int i = 0; i + 1 < targetWords.size(); i++) {
            if ("shape".equalsIgnoreCase(targetWords.get(i))
                    && "area".equalsIgnoreCase(targetWords.get(i + 1))) {
                targetWords.set(i + 1, "entity");
                return targetWords;
            }
        }
        return targetWords;
    }

    @Override
    protected void writeEntityToNBT(@Nonnull NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setBoolean("SpellEffectsEnabled", spellEffectsEnabled);
    }

    @Override
    protected void readEntityFromNBT(@Nonnull NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        spellEffectsEnabled = !tag.hasKey("SpellEffectsEnabled") || tag.getBoolean("SpellEffectsEnabled");
    }

    @Override
    public void writeSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeBoolean(spellEffectsEnabled);
    }

    @Override
    public void readSpawnData(io.netty.buffer.ByteBuf buffer) {
        super.readSpawnData(buffer);
        spellEffectsEnabled = buffer.readBoolean();
    }

    @Override
    protected boolean shouldScaleHeight() {
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (words == null) {
            return;
        }
        List<Entity> targets = collectTargets();
        List<String> targetWords = entityTargetWords();

        if (targets.isEmpty()) {
            return;
        }

        for (Entity target : targets) {
            if (this.getCaster() instanceof EntityPlayerMP) {
                SpellCreation.createSpell(targetWords, this, target, true, null, true);
            }
            if (this.world.isRemote) {
                SpellCreation.createSpell(targetWords, this, target, false, null, true);
            }
        }


        if (this.world.isRemote && spellEffectsEnabled && this.rand.nextInt(15) == 0) {
            double particleRadius = (0.5 + rand.nextDouble() * 0.3) * width / 2;
            float angle = rand.nextFloat() * (float) Math.PI * 2;
            Wizard.castParticlesWithoutRange(world, Element.MAGIC, new Vec3d(this.posX + particleRadius * MathHelper.cos(angle), this.posY + 0.1,
                    this.posZ + particleRadius * MathHelper.sin(angle)), 1);
        }

        if (!this.world.isRemote) {
            this.setDead();
        }
    }

    @Override
    public float getChestArea() {
        return this.width / 2;
    }
}
