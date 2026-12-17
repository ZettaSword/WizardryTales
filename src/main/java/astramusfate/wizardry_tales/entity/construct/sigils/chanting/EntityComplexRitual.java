package astramusfate.wizardry_tales.entity.construct.sigils.chanting;

import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.entity.construct.EntityMagicScaled;
import com.google.common.collect.Lists;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.entity.construct.EntityScaledConstruct;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.NBTExtras;
import electroblob.wizardry.util.ParticleBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

public abstract class EntityComplexRitual extends EntityMagicScaled {
    public Vec3d itemPos = new Vec3d(0, 0, 0);
    public List<ItemStack> ingredients = getIngredients();
    /**
     * May not be used, look in itemContained()
     **/
    public ItemStack result = stack(WizardryItems.spell_book);
    public boolean ritualStarted = false;
    public int ingUsed = 0;
    public int delay = 0;
    public int ingReq = 3;
    public static final int ANY_META = 32767;


    public EntityComplexRitual(World world, int ingRequired) {
        super(world);
        setSize(3.0f * 2, 0.2f);
        setMaxLife(120);
        this.setNoGravity(true);
        this.noClip = true;
        this.ingReq = ingRequired;
    }

    public EntityComplexRitual(World world, float size, int lifetime) {
        super(world);
        setSize(size, 0.2f);
        setMaxLife(lifetime);
        this.setNoGravity(true);
        this.noClip = true;
    }

    protected abstract Element getElement();

    protected abstract List<ItemStack> getIngredients();

    public void setMaxLife(int life) {
        this.lifetime = life;
    }

    public int getMaxLife() {
        return this.lifetime;
    }

    public int getLife() {
        return this.ticksExisted;
    }

    /**
     * Used generally for Rendering purposes
     **/
    public ItemStack itemContained() {
        return this.result;
    }

    /**
     * Used generally for Rendering purposes
     **/
    public void setResult(ItemStack stack) {
        this.result = stack;
    }

    /**
     * If this returns False, then Ritual stops even without starting!
     **/
    protected boolean firstTick() {
        return true;
    }

    /**
     * It happens when ritual ingredient is being consumed! You can't change the item will be consumed anyway
     **/
    protected void itemConsumed(EntityItem entity) {
        this.lifetime += Solver.asTicks(3);
    }

    /**
     * It happens when ritual ingredient is being consumed, if it returns false - not makes Beam effect!
     **/
    protected boolean isConsumedEffects(EntityItem entity) {
        return true;
    }

    /**
     * Happens each tick, usually not used
     **/
    protected void usualUpdate() {
    }

    /**
     * If all conditions met (returned True), then Ritual works as intended to, and activates tick()
     **/
    protected abstract boolean ritualStart();

    /**
     * If ritualStart(), then it happens
     **/
    protected abstract void tick();

    /**
     * When entity is very near to de-spawn, ritualEnd() happens. Do not forgot to check 'ritualStarted' in some cases.
     **/
    protected abstract void ritualEnd();

    /**
     * Called each tick ritual is proceed to conjure magical effects you want. Note: world.isRemote already was checked before calling this
     **/
    protected abstract void visualEffects();

    public boolean ritualStarted() {
        return ritualStarted;
    }

    public boolean ritualContinues() {
        return ingUsed >= ingReq;
    }

    public boolean findItem(Predicate<EntityItem> item, boolean bool) {
        List<EntityItem> entityItems = world.getEntitiesWithinAABB(EntityItem.class, this.getEntityBoundingBox().grow(1, 2, 1));
        for (EntityItem entityItem : entityItems) {
            if (this.delay == 0) {
                if (entityItem != null && !entityItem.getItem().isEmpty() && item.test(entityItem)) {
                    this.itemPos = entityItem.getPositionVector();
                    ingUsed++;
                    entityItem.getItem().shrink(1);
                    itemConsumed(entityItem);
                    if (isConsumedEffects(entityItem)) {
                        if (this.world.isRemote) {
                            double x = this.posX;
                            double z = this.posZ;
                            Vec3d target = new Vec3d(x, 255, z);
                            ParticleBuilder.create(ParticleBuilder.Type.BEAM).clr(ArcaneColor.byElement(this.getElement()))
                                    .pos(x, this.posY, z).target(target)
                                    .scale(2f).time(40).spawn(world);
                        }
                    }

                    for (ItemStack s : this.ingredients) {
                        if (s.getItem() == entityItem.getItem().getItem() && (bool ||
                                s.getMetadata() == entityItem.getItem().getMetadata())) {
                            this.ingredients.remove(s);
                            break;
                        }
                    }
                    this.delay = Solver.asTicks(2);
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox() {
        return null;
    }

    public ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    public ItemStack stack(Item item, int metadata) {
        return new ItemStack(item, 1, metadata);
    }

    public List<ItemStack> setIngredients(Item... stacks) {
        List<ItemStack> list = Lists.newArrayList();
        for (Item item : stacks) {
            list.add(new ItemStack(item));
        }
        return list;
    }

    public List<ItemStack> setIngredients(ItemStack... stacks) {
        List<ItemStack> list = Lists.newArrayList();
        Collections.addAll(list, stacks);
        return list;
    }

    public boolean matchesIngredients(Item item) {
        return this.ingredients.stream().anyMatch(s -> s.getItem() == item);
    }

    public boolean matchesIngredients(ItemStack item) {
        return this.ingredients.stream().anyMatch(s -> s.getItem() == item.getItem()
                && (s.getMetadata() == OreDictionary.WILDCARD_VALUE || s.getMetadata() == item.getMetadata()));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.delay > 0) this.delay -= 1;

        if (!ritualStarted()) {
            if (this.ticksExisted == 1) {
                if (!firstTick()) {
                    super.despawn();
                    return;
                }
                this.ritualStarted = ritualStart();
                itemPos = this.getPositionVector();
            } else if (this.ticksExisted <= (this.lifetime * 0.8f)) {
                this.ritualStarted = ritualStart();
            }
        }

        if (ritualStarted()) {
            if (ritualContinues()) {
                tick();
                if (world.isRemote) {
                    visualEffects();
                }
            } else {
                findItem(e -> matchesIngredients(e.getItem()) && e.ticksExisted >= 40, true);
            }
        }

        usualUpdate();
    }

    @Override
    public void despawn() {
        ritualEnd();
        super.despawn();
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.ritualStarted = (nbt.getBoolean("ritual_started"));
        this.itemPos = new Vec3d(nbt.getDouble("i_pos_x"), nbt.getDouble("i_pos_y"), nbt.getDouble("i_pos_z"));
        this.ingUsed = nbt.getInteger("ingUsed");
        this.ingReq = nbt.getInteger("ingReq");

        NBTTagList tagList = nbt.getTagList("Ingredients", Constants.NBT.TAG_COMPOUND);
        if (tagList.tagCount() > 0) {
            for (int i = 0; i < tagList.tagCount(); i++) {
                NBTTagCompound tag = tagList.getCompoundTagAt(i);
                byte slot = tag.getByte("Slot");
                if (slot >= 0 && slot < ingredients.size()) {
                    ingredients.set(slot, new ItemStack(tag));
                }
            }
        }

        NBTTagList result = nbt.getTagList("Result", Constants.NBT.TAG_COMPOUND);
        if (result.tagCount() > 0) {
            for (int i = 0; i < result.tagCount(); i++) {
                NBTTagCompound tag = result.getCompoundTagAt(i);
                this.result = new ItemStack(tag);
            }
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("ritual_started", this.ritualStarted);
        nbt.setDouble("i_pos_x", this.itemPos.x);
        nbt.setDouble("i_pos_y", this.itemPos.y);
        nbt.setDouble("i_pos_z", this.itemPos.z);
        nbt.setInteger("ingUsed", this.ingUsed);
        nbt.setInteger("ingReq", this.ingReq);

        NBTTagList itemList = new NBTTagList();
        if (ingredients.size() > 0) {
            for (int i = 0; i < ingredients.size(); i++) {
                ItemStack stack = ingredients.get(i);
                NBTTagCompound tag = new NBTTagCompound();
                tag.setByte("Slot", (byte) i);
                stack.writeToNBT(tag);
                itemList.appendTag(tag);
            }

            NBTExtras.storeTagSafely(nbt, "Ingredients", itemList);
        }

        NBTTagList result = new NBTTagList();
        ItemStack stack = this.result;
        NBTTagCompound tag = new NBTTagCompound();
        stack.writeToNBT(tag);
        result.appendTag(tag);

        NBTExtras.storeTagSafely(nbt, "Result", result);
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeBoolean(this.ritualStarted);
        //data.writeDouble(this.itemPos.x);
        //data.writeDouble(this.itemPos.y);
        //data.writeDouble(this.itemPos.z);
        data.writeInt(this.ingUsed);
        data.writeInt(this.ingReq);

    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        this.ritualStarted = data.readBoolean();
        //this.itemPos = new Vec3d(data.readDouble(), data.readDouble(), data.readDouble());
        this.ingUsed = data.readInt();
        this.ingReq = data.readInt();

    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

}
