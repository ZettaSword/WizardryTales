package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative, world-persistent framework for multi-chant magical operations. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class PendingMagicOperations extends WorldSavedData {
    public static final String PORTAL_TWO_POINT = "portal_two_point";
    private static final String DATA_NAME = WizardryTales.MODID + "_pending_magic_operations_v1";
    private static final Map<String, Handler> HANDLERS = new HashMap<>();
    private final Map<UUID, Operation> operations = new HashMap<>();

    public PendingMagicOperations() { super(DATA_NAME); }
    public PendingMagicOperations(String name) { super(name); }

    public interface Handler {
        boolean validate(WorldServer world, Operation operation, NBTTagCompound stage, EntityPlayerMP owner);
        boolean complete(WorldServer world, Operation operation, EntityPlayerMP owner);
        void cancel(WorldServer world, Operation operation, boolean loadStoredChunks);
    }

    public static void registerHandler(String type, Handler handler) {
        if (type != null && !type.trim().isEmpty() && handler != null) {
            HANDLERS.put(type.trim().toLowerCase(java.util.Locale.ROOT), handler);
        }
    }

    public static PendingMagicOperations get(World world) {
        if (world == null || world.isRemote) return null;
        WorldServer storageWorld = world instanceof WorldServer ? (WorldServer) world : null;
        if (storageWorld == null) return null;
        MinecraftServer server = storageWorld.getMinecraftServer();
        if (server != null && server.getWorld(0) != null) storageWorld = server.getWorld(0);
        MapStorage storage = storageWorld.getPerWorldStorage();
        PendingMagicOperations data = (PendingMagicOperations) storage.getOrLoadData(
                PendingMagicOperations.class, DATA_NAME);
        if (data == null) {
            data = new PendingMagicOperations();
            storage.setData(DATA_NAME, data);
        }
        return data;
    }

    public static Operation find(World world, UUID owner, String type) {
        PendingMagicOperations data = get(world);
        if (data == null || owner == null || type == null) return null;
        String normalized = type.toLowerCase(java.util.Locale.ROOT);
        for (Operation operation : data.operations.values()) {
            if (owner.equals(operation.owner) && normalized.equals(operation.type)) return operation;
        }
        return null;
    }

    public static Operation findById(World world, UUID id) {
        PendingMagicOperations data = get(world);
        return data == null || id == null ? null : data.operations.get(id);
    }

    public static boolean isActive(World world, String operationId) {
        if (operationId == null || operationId.isEmpty()) return false;
        try {
            Operation operation = findById(world, UUID.fromString(operationId));
            if (operation == null) return false;
            if (operation.expiresAt <= System.currentTimeMillis()) {
                cancel(world, operation.id, true);
                return false;
            }
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    public static Operation start(WorldServer world, UUID owner, String type, int requiredStages,
                                  long expiresAt, NBTTagCompound firstStage, EntityPlayerMP player) {
        PendingMagicOperations data = get(world);
        if (data == null || owner == null || type == null || player == null
                || requiredStages < 2 || requiredStages > 8 || firstStage == null) return null;
        Handler handler = HANDLERS.get(type.toLowerCase(java.util.Locale.ROOT));
        if (handler == null || !handler.validate(world, null, firstStage, player)) return null;
        Operation existing = find(world, owner, type);
        if (existing != null) cancel(world, existing.id, true);
        int maximum = Math.max(1, Math.min(256, Tales.chanting.pendingMagicMaximumOperations));
        if (data.operations.size() >= maximum) return null;
        Operation operation = new Operation(UUID.randomUUID(), owner,
                type.toLowerCase(java.util.Locale.ROOT), requiredStages, 1,
                System.currentTimeMillis(), expiresAt);
        operation.stages.add(firstStage.copy());
        data.operations.put(operation.id, operation);
        data.markDirty();
        return operation;
    }

    public static boolean advance(WorldServer world, UUID operationId, UUID owner, String type,
                                   NBTTagCompound stage, EntityPlayerMP player) {
        PendingMagicOperations data = get(world);
        if (data == null || operationId == null || owner == null || type == null || stage == null || player == null) return false;
        Operation operation = data.operations.get(operationId);
        if (operation == null || !owner.equals(operation.owner)
                || !type.equalsIgnoreCase(operation.type) || operation.stages.size() >= operation.requiredStages) return false;
        if (operation.expiresAt <= System.currentTimeMillis()) {
            cancel(world, operation.id, true);
            return false;
        }
        Handler handler = HANDLERS.get(operation.type);
        if (handler == null || !handler.validate(world, operation, stage, player)) {
            cancel(world, operation.id, true);
            return false;
        }
        operation.stages.add(stage.copy());
        operation.currentStage = operation.stages.size();
        data.markDirty();
        if (operation.currentStage < operation.requiredStages) return true;
        try {
            if (handler.complete(world, operation, player)) {
                data.operations.remove(operation.id);
                data.markDirty();
                return true;
            }
        } catch (RuntimeException failure) {
            WizardryTales.log.error("Pending magical operation {} failed during completion.", operation.type, failure);
        }
        cancel(world, operation.id, true);
        return false;
    }

    public static boolean cancel(World world, UUID operationId, boolean loadStoredChunks) {
        PendingMagicOperations data = get(world);
        if (data == null || operationId == null) return false;
        Operation operation = data.operations.remove(operationId);
        if (operation == null) return false;
        data.markDirty();
        Handler handler = HANDLERS.get(operation.type);
        if (handler != null) {
            try { handler.cancel(world instanceof WorldServer ? (WorldServer) world : null, operation, loadStoredChunks); }
            catch (RuntimeException failure) {
                WizardryTales.log.error("Pending magical operation {} failed during cleanup.", operation.type, failure);
            }
        }
        return true;
    }

    public static boolean cancelByOwner(World world, UUID owner, String type) {
        Operation operation = find(world, owner, type);
        return operation != null && cancel(world, operation.id, true);
    }

    public static Collection<Operation> snapshot(World world) {
        PendingMagicOperations data = get(world);
        return data == null ? Collections.<Operation>emptyList()
                : new ArrayList<>(data.operations.values());
    }

    @SubscribeEvent public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote
                || !(event.world instanceof WorldServer)
                || event.world.provider.getDimension() != 0) return;
        PendingMagicOperations data = get(event.world);
        if (data == null) return;
        long now = System.currentTimeMillis();
        MinecraftServer server = ((WorldServer) event.world).getMinecraftServer();
        for (Operation operation : new ArrayList<>(data.operations.values())) {
            if (operation.expiresAt <= now) {
                cancel(event.world, operation.id, true);
                break;
            }
            if (operation.currentStage >= operation.requiredStages) {
                Handler handler = HANDLERS.get(operation.type);
                if (handler == null || server == null) {
                    cancel(event.world, operation.id, true);
                    break;
                }
                EntityPlayerMP owner = server.getPlayerList().getPlayerByUUID(operation.owner);
                try {
                    if (handler.complete((WorldServer) event.world, operation, owner)) {
                        data.operations.remove(operation.id);
                        data.markDirty();
                    } else {
                        cancel(event.world, operation.id, true);
                    }
                } catch (RuntimeException failure) {
                    WizardryTales.log.error("Pending magical operation {} failed during recovery.", operation.type, failure);
                    cancel(event.world, operation.id, true);
                }
                break;
            }
        }
    }

    @SubscribeEvent public static void onPlayerDeath(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP) || event.getEntityLiving().world.isRemote) return;
        UUID owner = event.getEntityLiving().getUniqueID();
        cancelByOwner(event.getEntityLiving().world, owner, PORTAL_TWO_POINT);
    }

    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || event.player.world.isRemote) return;
        Operation operation = find(event.player.world, event.player.getUniqueID(), PORTAL_TWO_POINT);
        if (operation != null && operation.expiresAt <= System.currentTimeMillis()) {
            cancel(event.player.world, operation.id, true);
        }
    }

    @SubscribeEvent public static void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == null || event.getWorld().isRemote
                || event.getWorld().provider.getDimension() != 0) return;
        // WorldSavedData owns persistence. No pending state is kept in process-local maps.
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        operations.clear();
        NBTTagList list = tag.getTagList("Operations", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            try {
                Operation operation = Operation.read(list.getCompoundTagAt(i));
                if (operation != null) operations.put(operation.id, operation);
            } catch (RuntimeException malformed) {
                WizardryTales.log.warn("Skipping malformed persisted magical operation {}.", i, malformed);
            }
        }
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Operation operation : operations.values()) list.appendTag(operation.write());
        tag.setTag("Operations", list);
        return tag;
    }

    public static final class Operation {
        public final UUID id;
        public final UUID owner;
        public final String type;
        public final int requiredStages;
        public int currentStage;
        public final long createdAt;
        public final long expiresAt;
        private final List<NBTTagCompound> stages = new ArrayList<>();

        private Operation(UUID id, UUID owner, String type, int requiredStages, int currentStage,
                          long createdAt, long expiresAt) {
            this.id = id; this.owner = owner; this.type = type;
            this.requiredStages = requiredStages; this.currentStage = currentStage;
            this.createdAt = createdAt; this.expiresAt = expiresAt;
        }

        public int getStageCount() { return stages.size(); }
        public NBTTagCompound getStage(int index) {
            return index < 0 || index >= stages.size() ? null : stages.get(index).copy();
        }

        private NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setUniqueId("Id", id); tag.setUniqueId("Owner", owner);
            tag.setString("Type", type); tag.setInteger("RequiredStages", requiredStages);
            tag.setInteger("CurrentStage", currentStage); tag.setLong("CreatedAt", createdAt);
            tag.setLong("ExpiresAt", expiresAt);
            NBTTagList values = new NBTTagList();
            for (NBTTagCompound stage : stages) values.appendTag(stage.copy());
            tag.setTag("Stages", values);
            return tag;
        }

        private static Operation read(NBTTagCompound tag) {
            if (!tag.hasUniqueId("Id") || !tag.hasUniqueId("Owner") || !tag.hasKey("Type")) return null;
            int required = Math.max(2, Math.min(8, tag.getInteger("RequiredStages")));
            NBTTagList values = tag.getTagList("Stages", Constants.NBT.TAG_COMPOUND);
            if (values.tagCount() == 0 || values.tagCount() > required) return null;
            Operation operation = new Operation(tag.getUniqueId("Id"), tag.getUniqueId("Owner"),
                    tag.getString("Type"), required, Math.min(required, values.tagCount()),
                    tag.getLong("CreatedAt"), tag.getLong("ExpiresAt"));
            for (int i = 0; i < values.tagCount(); i++) operation.stages.add(values.getCompoundTagAt(i).copy());
            return operation;
        }
    }
}
