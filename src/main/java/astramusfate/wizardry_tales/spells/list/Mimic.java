package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.spell.SpellRay;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.registry.WizardryItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.UUID;

@Mod.EventBusSubscriber
public class Mimic extends SpellRay {

    public static final String NBT_MIMIC_UUID = "mimicCaster";
    public static final String NBT_CX = "mimic_cx";
    public static final String NBT_CY = "mimic_cy";
    public static final String NBT_CZ = "mimic_cz";
    public static final String NBT_TX = "mimic_tx";
    public static final String NBT_TY = "mimic_ty";
    public static final String NBT_TZ = "mimic_tz";
    public static final String NBT_UNTIL = "mimic_until";

    public Mimic() {
        super(WizardryTales.MODID, "mimic", SpellActions.POINT, false);
        this.soundValues(0.6f, 1.0f, 0.2f);
    }

    @Override
    protected boolean onEntityHit(World world, Entity target, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("Mimic", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (target == null) {
                SpellErrorHandler.logWarning("onEntityHit", "Target is null", this);
                return false;
            }

            if (!EntityUtils.isLiving(target)) {
                return false;
            }

            EntityLivingBase victim = (EntityLivingBase) target;
            if (!SpellErrorHandler.validateTarget(victim, this)) {
                return false;
            }

            if (world.isRemote) {
                try {
                    for (int i = 0; i < 6; i++) {
                        ParticleBuilder.create(Type.SPARKLE, world.rand, target.posX, target.posY + target.getEyeHeight(), target.posZ, 0.2, false)
                                .clr(0.6f, 0.0f, 0.8f)
                                .spawn(world);
                    }
                } catch (Exception e) {
                    WizardryTales.log.debug("Mimic hit particles could not be spawned.", e);
                }
                return true;
            }

            NBTTagCompound tag = victim.getEntityData();

            try {
                if (tag.hasUniqueId(NBT_MIMIC_UUID)
                        && caster.getUniqueID().equals(tag.getUniqueId(NBT_MIMIC_UUID))) {
                    clearControl(tag);
                    return true;
                }

                tag.setUniqueId(NBT_MIMIC_UUID, caster.getUniqueID());
                tag.setDouble(NBT_CX, caster.posX);
                tag.setDouble(NBT_CY, caster.posY);
                tag.setDouble(NBT_CZ, caster.posZ);
                tag.setDouble(NBT_TX, victim.posX);
                tag.setDouble(NBT_TY, victim.posY);
                tag.setDouble(NBT_TZ, victim.posZ);

                tag.removeTag(NBT_UNTIL);
                return true;
            } catch (Exception e) {
                SpellErrorHandler.logError("onEntityHit", "Failed to set NBT data: " + e.getMessage(), this);
                return false;
            }
        });
    }

    @Override
    protected boolean onBlockHit(World world, BlockPos pos, EnumFacing side, Vec3d hit, EntityLivingBase caster, Vec3d origin, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    @Override
    protected boolean onMiss(World world, EntityLivingBase caster, Vec3d origin, Vec3d direction, int ticksInUse, SpellModifiers modifiers) {
        return false;
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent e) {
        try {
            EntityLivingBase ent = e.getEntityLiving();
            if (ent == null || ent.world == null) return;

            World world = ent.world;
            if (world.isRemote) return;

            NBTTagCompound tag = ent.getEntityData();
            if (!tag.hasUniqueId(NBT_MIMIC_UUID)) return;

            UUID casterId = tag.getUniqueId(NBT_MIMIC_UUID);
            if (casterId == null) return;

            Entity caster = EntityUtils.getEntityByUUID(world, casterId);
            if (!(caster instanceof EntityLivingBase) || caster.isDead) {
                clearControl(tag);
                return;
            }

            double cx = tag.getDouble(NBT_CX);
            double cy = tag.getDouble(NBT_CY);
            double cz = tag.getDouble(NBT_CZ);
            double tx = tag.getDouble(NBT_TX);
            double ty = tag.getDouble(NBT_TY);
            double tz = tag.getDouble(NBT_TZ);

            if (!isValidCoordinate(cx) || !isValidCoordinate(cy) || !isValidCoordinate(cz) ||
                    !isValidCoordinate(tx) || !isValidCoordinate(ty) || !isValidCoordinate(tz)) {
                clearControl(tag);
                return;
            }

            double dx = caster.posX - cx;
            double dy = caster.posY - cy;
            double dz = caster.posZ - cz;

            // Limit movement range to prevent teleportation exploits
            double maxRange = 50.0;
            if (Math.abs(dx) > maxRange || Math.abs(dy) > maxRange || Math.abs(dz) > maxRange) {
                clearControl(tag);
                return;
            }

            double targetX = tx + dx;
            double targetY = ty + dy;
            double targetZ = tz + dz;

            double newX = targetX;
            double newY = targetY;
            double newZ = targetZ;

            if (isValidCoordinate(newX) && isValidCoordinate(newY) && isValidCoordinate(newZ)) {
                // Try to find a safe position to teleport to
                BlockPos targetPos = new BlockPos(newX, newY, newZ);

                // Check if the target position is inside a solid block
                if (world.getBlockState(targetPos).getMaterial().blocksMovement()) {
                    // Try stepping up by 1 block if on ground
                    if (ent.onGround && !world.getBlockState(targetPos.up()).getMaterial().blocksMovement()) {
                        newY = targetPos.up().getY();
                    } else {
                        // Don't move if we can't find a safe position
                        return;
                    }
                }

                // Additional check for the head position (for 2-block tall mobs)
                BlockPos headPos = new BlockPos(newX, newY + 1, newZ);
                if (world.getBlockState(headPos).getMaterial().blocksMovement() && ent.height > 1.0) {
                    return; // Don't move, would suffocate
                }

                // Use entity.move for proper collision handling
                double deltaX = newX - ent.posX;
                double deltaY = newY - ent.posY;
                double deltaZ = newZ - ent.posZ;
                ent.move(net.minecraft.entity.MoverType.SELF, deltaX, deltaY, deltaZ);
            }

        } catch (Exception ex) {
            WizardryTales.log.error("[Mimic] Error in living update event: " + ex.getMessage(), ex);
        }
    }

    private static boolean isValidCoordinate(double coord) {
        return !Double.isNaN(coord) && !Double.isInfinite(coord) && Math.abs(coord) < 30000000;
    }

    private static void clearControl(NBTTagCompound tag) {
        tag.removeTag(NBT_MIMIC_UUID);
        tag.removeTag(NBT_CX);
        tag.removeTag(NBT_CY);
        tag.removeTag(NBT_CZ);
        tag.removeTag(NBT_TX);
        tag.removeTag(NBT_TY);
        tag.removeTag(NBT_TZ);
        tag.removeTag(NBT_UNTIL);
    }
}
