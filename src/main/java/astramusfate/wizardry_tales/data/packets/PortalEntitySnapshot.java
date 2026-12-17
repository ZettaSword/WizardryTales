package astramusfate.wizardry_tales.data.packets;

import io.netty.buffer.Unpooled;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import java.io.IOException;
import java.util.List;

/** Only wire-visible information. Never serialize an entity's save data, inventory,
 * passengers or Forge capabilities for a remote view. Serialize on the server thread. */
public final class PortalEntitySnapshot {
    private static final int MAX_BYTES = 64 * 1024;
    private static final int MAX_EFFECTS = 32;
    private PortalEntitySnapshot() { }

    static NBTTagCompound capture(Entity entity) {
        ResourceLocation type = EntityList.getKey(entity);
        boolean player = entity instanceof EntityPlayer;
        if (type == null && !player) return null;
        PacketBuffer payload = new PacketBuffer(Unpooled.buffer(256, MAX_BYTES));
        try {
            entity.getDataManager().writeEntries(payload);
            if (entity instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) entity;
                for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
                    // Vanilla share tags, including the two held stacks only.
                    payload.writeItemStack(living.getItemStackFromSlot(slot));
                }
                int remaining = Math.min(MAX_EFFECTS, living.getActivePotionEffects().size());
                payload.writeByte(remaining);
                for (PotionEffect effect : living.getActivePotionEffects()) {
                    if (remaining-- <= 0) break;
                    payload.writeVarInt(Potion.getIdFromPotion(effect.getPotion()));
                    payload.writeVarInt(Math.max(0, effect.getDuration()));
                    payload.writeByte(effect.getAmplifier());
                    payload.writeBoolean(effect.getIsAmbient());
                    payload.writeBoolean(effect.doesShowParticles());
                }
            }
            byte[] data = new byte[payload.readableBytes()];
            payload.readBytes(data);
            NBTTagCompound snapshot = new NBTTagCompound();
            snapshot.setString("type", player ? "player" : type.toString());
            snapshot.setUniqueId("uuid", entity.getUniqueID());
            snapshot.setByteArray("visual", data);
            return snapshot;
        } catch (IOException failure) {
            throw new IllegalArgumentException("Invalid portal entity metadata", failure);
        } finally {
            payload.release();
        }
    }

    /** Apply public data only to the isolated client replica. Never run potion
     * gameplay callbacks against the current player or tick the replica's AI. */
    public static void apply(Entity replica, NBTTagCompound snapshot) {
        byte[] data = snapshot.getByteArray("visual");
        if (data.length == 0 || data.length > MAX_BYTES || !replica.world.isRemote
                || !replica.getUniqueID().equals(snapshot.getUniqueId("uuid"))) {
            throw new IllegalArgumentException("Invalid portal replica");
        }
        PacketBuffer payload = new PacketBuffer(Unpooled.wrappedBuffer(data));
        try {
            List<EntityDataManager.DataEntry<?>> entries = EntityDataManager.readEntries(payload);
            if (entries != null) replica.getDataManager().setEntryValues(entries);
            if (replica instanceof EntityLivingBase) {
                EntityLivingBase living = (EntityLivingBase) replica;
                for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
                    living.setItemStackToSlot(slot, payload.readItemStack());
                }
                int effects = payload.readUnsignedByte();
                if (effects > MAX_EFFECTS) throw new IllegalArgumentException("Invalid effect count");
                living.getActivePotionMap().clear();
                for (int i = 0; i < effects; i++) {
                    Potion type = Potion.getPotionById(payload.readVarInt());
                    int duration = payload.readVarInt(), level = payload.readUnsignedByte();
                    boolean ambient = payload.readBoolean(), visible = payload.readBoolean();
                    if (type != null && duration > 0) living.getActivePotionMap().put(type,
                            new PotionEffect(type, duration, level, ambient, visible));
                }
            }
            if (payload.isReadable()) throw new IllegalArgumentException("Trailing portal metadata");
        } catch (IOException failure) {
            throw new IllegalArgumentException("Unreadable portal entity metadata", failure);
        } finally {
            payload.release();
        }
    }
}
