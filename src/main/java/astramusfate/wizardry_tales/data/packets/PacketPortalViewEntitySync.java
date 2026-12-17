package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.io.IOException;

/** Bounded remote entity spawn, movement and removal updates for one portal view. */
public final class PacketPortalViewEntitySync implements IMessage {
    public static final byte REMOVE = 0;
    public static final byte SPAWN_OR_REFRESH = 1;
    public static final byte MOVE = 2;

    private int portalEntityId;
    private long lease;
    public long getLease() { return lease; }
    private int dimension;
    private int remoteEntityId;
    private byte action;
    private double x;
    private double y;
    private double z;
    private double motionX;
    private double motionY;
    private double motionZ;
    private float yaw;
    private float pitch;
    private float headYaw;
    private boolean onGround;
    private NBTTagCompound entityData;

    public PacketPortalViewEntitySync() { }

    public PacketPortalViewEntitySync(long lease, int portalEntityId, int dimension, int remoteEntityId, byte action,
                                      double x, double y, double z, double motionX, double motionY,
                                      double motionZ, float yaw, float pitch, float headYaw,
                                      boolean onGround, NBTTagCompound entityData) {
        this.lease = lease;
        this.portalEntityId = portalEntityId;
        this.dimension = dimension;
        this.remoteEntityId = remoteEntityId;
        this.action = action;
        this.x = x;
        this.y = y;
        this.z = z;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        this.yaw = yaw;
        this.pitch = pitch;
        this.headYaw = headYaw;
        this.onGround = onGround;
        this.entityData = entityData == null ? null : entityData.copy();
    }

    @Override public void toBytes(ByteBuf buffer) {
        buffer.writeLong(lease);
        buffer.writeInt(portalEntityId);
        buffer.writeInt(dimension);
        buffer.writeInt(remoteEntityId);
        buffer.writeByte(action);
        if (action == REMOVE) return;
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeDouble(motionX);
        buffer.writeDouble(motionY);
        buffer.writeDouble(motionZ);
        buffer.writeFloat(yaw);
        buffer.writeFloat(pitch);
        buffer.writeFloat(headYaw);
        buffer.writeBoolean(onGround);
        buffer.writeBoolean(entityData != null);
        if (entityData != null) new PacketBuffer(buffer).writeCompoundTag(entityData);
    }

    @Override public void fromBytes(ByteBuf buffer) {
        lease = buffer.readLong();
        portalEntityId = buffer.readInt();
        dimension = buffer.readInt();
        remoteEntityId = buffer.readInt();
        action = buffer.readByte();
        if (action == REMOVE) return;
        if (action != SPAWN_OR_REFRESH && action != MOVE) throw new IllegalArgumentException("Invalid portal entity action");
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        motionX = buffer.readDouble();
        motionY = buffer.readDouble();
        motionZ = buffer.readDouble();
        yaw = buffer.readFloat();
        pitch = buffer.readFloat();
        headYaw = buffer.readFloat();
        onGround = buffer.readBoolean();
        if (buffer.readBoolean()) {
            try {
                entityData = new PacketBuffer(buffer).readCompoundTag();
            } catch (IOException exception) {
                throw new IllegalStateException("Could not deserialize portal-view entity data.", exception);
            }
        } else {
            entityData = null;
        }
    }

    public int getPortalEntityId() { return portalEntityId; }
    public int getDimension() { return dimension; }
    public int getRemoteEntityId() { return remoteEntityId; }
    public byte getAction() { return action; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }
    public double getMotionX() { return motionX; }
    public double getMotionY() { return motionY; }
    public double getMotionZ() { return motionZ; }
    public float getYaw() { return yaw; }
    public float getPitch() { return pitch; }
    public float getHeadYaw() { return headYaw; }
    public boolean isOnGround() { return onGround; }
    public NBTTagCompound getEntityData() { return entityData == null ? null : entityData.copy(); }

    public static final class Handler implements IMessageHandler<PacketPortalViewEntitySync, IMessage> {
        @Override public IMessage onMessage(PacketPortalViewEntitySync message, MessageContext context) {
            if (context.side.isClient()) WizardryTales.proxy.handlePortalViewEntitySync(context.netHandler, message);
            return null;
        }
    }
}
