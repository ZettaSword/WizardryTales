package astramusfate.wizardry_tales.chanting;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentString;

import java.util.UUID;

/** Bounded, server-authoritative magical guidance for a located entity or biome. */
public final class LocateManager {
    private static final String PREFIX = "wizardry_tales_locate_";
    private static final String ACTIVE = PREFIX + "active";
    private static final String TARGET = PREFIX + "target";
    private static final String NAME = PREFIX + "name";
    private static final String DIMENSION = PREFIX + "dimension";
    private static final String X = PREFIX + "x";
    private static final String Y = PREFIX + "y";
    private static final String Z = PREFIX + "z";
    private static final String EXPIRES = PREFIX + "expires";
    private static final String RANGE = PREFIX + "range";
    private static final String POWER = PREFIX + "power";
    private static final String LAST_MESSAGE = PREFIX + "last_message";
    private static final String FIXED_POSITION = PREFIX + "fixed_position";

    private LocateManager() { }

    public static boolean track(EntityLivingBase caster, Entity target, String label,
                                int range, int durationSeconds, int power) {
        if (caster == null || target == null || caster.world.isRemote || target.world != caster.world
                || target.getDistanceSq(caster) > (double) range * range) return false;
        NBTTagCompound data = caster.getEntityData();
        clearData(data);
        data.setBoolean(ACTIVE, true);
        data.setUniqueId(TARGET, target.getUniqueID());
        data.setString(NAME, label == null || label.isEmpty() ? target.getName() : label);
        data.setInteger(DIMENSION, caster.dimension);
        data.setLong(EXPIRES, caster.world.getTotalWorldTime() + Math.max(1, durationSeconds) * 20L);
        data.setInteger(RANGE, Math.max(1, Math.min(512, range)));
        data.setInteger(POWER, Math.max(1, Math.min(100, power)));
        return true;
    }

    public static boolean trackPosition(EntityLivingBase caster, net.minecraft.util.math.BlockPos target,
                                        String label, int range, int durationSeconds, int power) {
        if (caster == null || target == null || caster.world.isRemote) return false;
        net.minecraft.util.math.Vec3d center = new net.minecraft.util.math.Vec3d(
                target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        if (caster.getPositionVector().squareDistanceTo(center) > (double) range * range) return false;
        NBTTagCompound data = caster.getEntityData();
        clearData(data);
        data.setBoolean(ACTIVE, true);
        data.setBoolean(FIXED_POSITION, true);
        data.setString(NAME, label == null ? "destination" : label);
        data.setInteger(DIMENSION, caster.dimension);
        data.setInteger(X, target.getX());
        data.setInteger(Y, target.getY());
        data.setInteger(Z, target.getZ());
        data.setLong(EXPIRES, caster.world.getTotalWorldTime() + Math.max(1, durationSeconds) * 20L);
        data.setInteger(RANGE, Math.max(1, Math.min(512, range)));
        data.setInteger(POWER, Math.max(1, Math.min(100, power)));
        return true;
    }

    /** Called with server entity ticks; message output is bounded to once per second. */
    public static void tick(EntityLivingBase caster) {
        if (caster == null || caster.world.isRemote) return;
        NBTTagCompound data = caster.getEntityData();
        if (!data.getBoolean(ACTIVE)) return;
        long now = caster.world.getTotalWorldTime();
        if (now >= data.getLong(EXPIRES) || caster.dimension != data.getInteger(DIMENSION)) {
            clear(caster, false);
            return;
        }
        Entity target = resolveTarget(caster, data);
        net.minecraft.util.math.Vec3d point;
        String label = data.getString(NAME);
        if (data.getBoolean(FIXED_POSITION)) {
            point = new net.minecraft.util.math.Vec3d(data.getInteger(X) + 0.5D,
                    data.getInteger(Y) + 0.5D, data.getInteger(Z) + 0.5D);
        } else {
            if (target == null || target.isDead || target.dimension != caster.dimension) {
                clear(caster, true);
                return;
            }
            point = target.getPositionVector().add(new net.minecraft.util.math.Vec3d(0.0D, target.height * 0.5D, 0.0D));
        }
        double distance = caster.getPositionVector().add(new net.minecraft.util.math.Vec3d(
                0.0D, caster.height * 0.5D, 0.0D)).distanceTo(point);
        if (distance > data.getInteger(RANGE)) {
            clear(caster, true);
            return;
        }
        if (!(caster instanceof EntityPlayer) || now - data.getLong(LAST_MESSAGE) < 20L) return;
        data.setLong(LAST_MESSAGE, now);
        String vertical = point.y > caster.posY + caster.height + 5.0D ? " and above"
                : point.y < caster.posY - 5.0D ? " and below" : "";
        String approximate = approximateDistance(distance, data.getInteger(POWER));
        ((EntityPlayer) caster).sendStatusMessage(new TextComponentString(
                "Locate: " + direction(caster, point) + vertical + ", " + approximate + " from " + label + "."), true);
    }

    public static boolean cancel(EntityLivingBase caster) {
        if (caster == null || caster.world.isRemote || !caster.getEntityData().getBoolean(ACTIVE)) return false;
        clear(caster, false);
        return true;
    }

    private static Entity resolveTarget(EntityLivingBase caster, NBTTagCompound data) {
        if (!data.hasUniqueId(TARGET)) return null;
        UUID id = data.getUniqueId(TARGET);
        Entity player = caster.world.getPlayerEntityByUUID(id);
        if (player != null) return player;
        for (Entity entity : caster.world.loadedEntityList) if (id.equals(entity.getUniqueID())) return entity;
        return null;
    }

    private static String direction(EntityLivingBase caster, net.minecraft.util.math.Vec3d point) {
        double dx = point.x - caster.posX;
        double dz = point.z - caster.posZ;
        String[] directions = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
        int index = (int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4.0D));
        return directions[(index + directions.length) % directions.length];
    }

    private static String approximateDistance(double distance, int power) {
        int step = Math.max(4, 32 / Math.max(1, Math.min(8, power)));
        if (distance < step) return "very close";
        int low = (int) (Math.floor(distance / step) * step);
        int high = low + step;
        return "about " + low + "–" + high + " blocks away";
    }

    private static void clear(EntityLivingBase caster, boolean lost) {
        clearData(caster.getEntityData());
        if (lost && caster instanceof EntityPlayer) {
            ((EntityPlayer) caster).sendStatusMessage(new TextComponentString("Magical tracking lost its target."), true);
        }
    }

    private static void clearData(NBTTagCompound data) {
        for (String key : new String[]{ACTIVE, TARGET, NAME, DIMENSION, X, Y, Z, EXPIRES,
                RANGE, POWER, LAST_MESSAGE, FIXED_POSITION}) data.removeTag(key);
    }
}
