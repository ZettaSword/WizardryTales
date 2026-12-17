package astramusfate.wizardry_tales.entity.mount;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.World;

/**
 * Base class for all Witch's Broom mounts with different tiers
 */
public class EntityWitchBroom extends EntityMagicalMount {

    private static final DataParameter<Integer> BROOM_TIER = EntityDataManager.<Integer>createKey(EntityWitchBroom.class, DataSerializers.VARINT);

    public enum BroomTier {
        WOODEN(0.15D, 0.8D, 0.3D, "wooden_witch_broom"),
        GOLDEN(0.20D, 1.0D, 0.4D, "golden_witch_broom"),
        IRON(0.25D, 1.2D, 0.5D, "iron_witch_broom"),
        DIAMOND(0.35D, 1.5D, 0.6D, "diamond_witch_broom");

        public final double speed;
        public final double maxSpeed;
        public final double ascendSpeed;
        public final String itemName;

        BroomTier(double speed, double maxSpeed, double ascendSpeed, String itemName) {
            this.speed = speed;
            this.maxSpeed = maxSpeed;
            this.ascendSpeed = ascendSpeed;
            this.itemName = itemName;
        }
    }

    private BroomTier tier = BroomTier.WOODEN;
    private int durability = -1;
    private int maxDurability = -1;

    public EntityWitchBroom(World worldIn) {
        super(worldIn);
        this.setSize(0.7F, 0.5F);
    }

    public EntityWitchBroom(World worldIn, double x, double y, double z, BroomTier tier) {
        this(worldIn);
        this.setPosition(x, y, z);
        this.setBroomTier(tier);

        if (tier == BroomTier.DIAMOND) {
            this.maxDurability = 1500;
            this.durability = this.maxDurability;
        }
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(BROOM_TIER, BroomTier.WOODEN.ordinal());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (!this.world.isRemote && this.tier == BroomTier.DIAMOND && this.durability > 0) {
            if (this.isBeingRidden() && this.ticksExisted % 20 == 0) {
                this.durability--;

                if (this.durability <= 0) {
                    if (this.getControllingPassenger() instanceof EntityPlayer) {
                        EntityPlayer player = (EntityPlayer) this.getControllingPassenger();
                        player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("Your Diamond Witch's Broom has broken!"), true);
                    }
                    this.setDead();

                    for (int i = 0; i < 20; i++) {
                        this.world.spawnParticle(EnumParticleTypes.ITEM_CRACK,
                                this.posX + (this.rand.nextDouble() - 0.5D) * this.width,
                                this.posY + this.rand.nextDouble() * this.height,
                                this.posZ + (this.rand.nextDouble() - 0.5D) * this.width,
                                (this.rand.nextDouble() - 0.5D) * 0.2D,
                                this.rand.nextDouble() * 0.2D,
                                (this.rand.nextDouble() - 0.5D) * 0.2D,
                                Item.getIdFromItem(net.minecraft.init.Items.DIAMOND));
                    }
                } else if (this.durability < 100 && this.durability % 20 == 0) {
                    this.world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL,
                            this.posX, this.posY, this.posZ, 0, 0, 0);
                }
            }
        }

        if (this.world.isRemote && this.isBeingRidden()) {
            EnumParticleTypes particle = EnumParticleTypes.SPELL;

            switch (this.getBroomTier()) {
                case GOLDEN:
                    particle = EnumParticleTypes.VILLAGER_HAPPY;
                    break;
                case IRON:
                    particle = EnumParticleTypes.REDSTONE;
                    break;
                case DIAMOND:
                    particle = EnumParticleTypes.SPELL_INSTANT;
                    break;
            }

            if (Math.abs(this.motionX) > 0.01D || Math.abs(this.motionZ) > 0.01D || Math.abs(this.motionY) > 0.01D) {
                this.world.spawnParticle(particle,
                        this.posX - this.motionX * 0.5D,
                        this.posY - 0.2D,
                        this.posZ - this.motionZ * 0.5D,
                        0, 0, 0);
            }
        }
    }

    @Override
    protected double getMountSpeed() {
        return this.getBroomTier().speed;
    }

    @Override
    protected void updateMotion(EntityPlayer player) {
        BroomTier activeTier = this.getBroomTier();
        this.maxSpeed = activeTier.maxSpeed;
        this.mountSpeed = activeTier.speed;

        super.updateMotion(player);
    }

    @Override
    protected double getAscendSpeed() {
        return this.getBroomTier().ascendSpeed;
    }

    @Override
    protected void dropAsItem() {
        if (this.tier != null) {
            Item item = Item.getByNameOrId(WizardryTales.MODID + ":" + this.tier.itemName);
            if (item != null) {
                ItemStack stack = new ItemStack(item);

                if (this.tier == BroomTier.DIAMOND && this.durability > 0) {
                    NBTTagCompound nbt = new NBTTagCompound();
                    nbt.setInteger("BroomDurability", this.durability);
                    nbt.setInteger("BroomMaxDurability", this.maxDurability);
                    stack.setTagCompound(nbt);
                }

                this.entityDropItem(stack, 0.0F);
            }
        }
    }

    public void setBroomTier(BroomTier tier) {
        this.tier = tier;
        this.dataManager.set(BROOM_TIER, tier.ordinal());
    }

    public BroomTier getBroomTier() {
        try {
            int tierOrdinal = this.dataManager.get(BROOM_TIER);
            if (tierOrdinal >= 0 && tierOrdinal < BroomTier.values().length) {
                return BroomTier.values()[tierOrdinal];
            }
        } catch (Exception e) {
        }
        return this.tier;
    }

    public int getDurability() {
        return this.durability;
    }

    public int getMaxDurability() {
        return this.maxDurability;
    }

    public void setDurability(int durability, int maxDurability) {
        this.durability = durability;
        this.maxDurability = maxDurability;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("BroomTier", this.tier.ordinal());
        if (this.durability > 0) {
            compound.setInteger("Durability", this.durability);
            compound.setInteger("MaxDurability", this.maxDurability);
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("BroomTier")) {
            int tierOrdinal = compound.getInteger("BroomTier");
            if (tierOrdinal >= 0 && tierOrdinal < BroomTier.values().length) {
                this.tier = BroomTier.values()[tierOrdinal];
            }
        }
        if (compound.hasKey("Durability")) {
            this.durability = compound.getInteger("Durability");
            this.maxDurability = compound.getInteger("MaxDurability");
        }
    }
}
