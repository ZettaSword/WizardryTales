package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import electroblob.wizardry.event.SpellCastEvent;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.registry.WizardryItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Mana Loop spell - Stores 30% of mana spent over 20 seconds and refunds it.
 * Sorcery, Advanced tier spell.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class ManaLoop extends Spell {

    public static class ManaLoopData {
        public double manaStored;
        public long endTime;
        public String playerName;
        public float refundPercentage;

        public ManaLoopData(double manaStored, long endTime, String playerName, float refundPercentage) {
            this.manaStored = manaStored;
            this.endTime = endTime;
            this.playerName = playerName;
            this.refundPercentage = refundPercentage;
        }
    }

    private static final Map<UUID, ManaLoopData> activeLoops = new HashMap<>();

    public ManaLoop() {
        super(WizardryTales.MODID, "mana_loop", SpellActions.IMBUE, false);
        this.addProperties(DURATION, EFFECT_STRENGTH);
        this.soundValues(1.0f, 1.1f, 0.2f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("ManaLoop", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 400.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
            float efficiency = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_STRENGTH, 0.3f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);

            duration = Math.max(200, Math.min(duration, 1200));
            efficiency = Math.max(0.1f, Math.min(efficiency, 0.8f));

            UUID casterId = caster.getUniqueID();
            if (casterId == null) {
                SpellErrorHandler.logError("cast", "Could not get caster UUID", this);
                return false;
            }

            try {
                synchronized (activeLoops) {
                    if (activeLoops.containsKey(casterId)) {
                        try {
                        } catch (Exception e) {
                            SpellErrorHandler.logWarning("cast", "Failed to send already active message: " + e.getMessage(), this);
                        }
                        return false;
                    }

                    long endTime = world.getTotalWorldTime() + duration;
                    activeLoops.put(casterId, new ManaLoopData(0.0, endTime, caster.getName(), efficiency));
                }

                if (!world.isRemote) {
                    try {
                        caster.sendMessage(new TextComponentString(TextFormatting.BLUE + "Mana Loop activated! " +
                                String.format("%.0f%%", efficiency * 100) + " efficiency for " + (duration / 20) + " seconds."));
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to send activation message: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote) {
                    try {
                        int particleCount = Math.min(30, (int) (efficiency * 60));
                        for (int i = 0; i < particleCount; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / particleCount;
                                double radius = 1.5 + world.rand.nextDouble() * 0.5;

                                double x = caster.posX + Math.cos(angle) * radius;
                                double z = caster.posZ + Math.sin(angle) * radius;
                                double y = caster.posY + world.rand.nextDouble() * caster.height + 0.5;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.SPARK)
                                            .pos(x, y, z)
                                            .vel(0, 0.1, 0)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn mana loop particles: " + e.getMessage(), this);
                    }
                }

                try {
                    world.playSound(null, caster.posX, caster.posY, caster.posZ,
                            SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 1.0F, 1.2F);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play mana loop sound: " + e.getMessage(), this);
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in mana loop execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    /**
     * Track mana expenditure for active mana loops
     */
    @SubscribeEvent
    public static void onSpellCast(SpellCastEvent.Post event) {
        if (!(event.getCaster() instanceof EntityPlayer)) return;
        if (event.getSpell() instanceof ManaLoop) return;

        EntityPlayer player = (EntityPlayer) event.getCaster();
        UUID playerId = player.getUniqueID();

        if (activeLoops.containsKey(playerId)) {
            ManaLoopData loopData = activeLoops.get(playerId);

            double manaCost = Math.max(0.0, event.getSpell().getCost()
                    * event.getModifiers().get(SpellModifiers.COST));
            double manaToStore = manaCost * loopData.refundPercentage;

            loopData.manaStored += manaToStore;

            activeLoops.put(playerId, loopData);
        }
    }

    /**
     * Process mana loops and refund mana when they expire
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Iterator<Map.Entry<UUID, ManaLoopData>> iterator = activeLoops.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, ManaLoopData> entry = iterator.next();
            UUID playerId = entry.getKey();
            ManaLoopData loopData = entry.getValue();

            EntityPlayer player = null;
            for (World world : net.minecraftforge.common.DimensionManager.getWorlds()) {
                player = world.getPlayerEntityByUUID(playerId);
                if (player != null) break;
            }

            if (player != null) {
                if (player.world.getTotalWorldTime() >= loopData.endTime) {
                    ISoul soul = Mana.getSoul(player);
                    if (soul != null && loopData.manaStored > 0) {
                        soul.addMana(player, loopData.manaStored);

                        player.sendMessage(new TextComponentString(
                                TextFormatting.GREEN + "Mana Loop expired! Refunded " +
                                        String.format("%.1f", loopData.manaStored) + " mana."));

                        player.world.playSound(null, player.posX, player.posY, player.posZ,
                                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS,
                                1.0f, 1.5f);

                        if (player instanceof EntityPlayerMP) {
                            spawnRefundParticles(player.world, player);
                        }
                    }

                    iterator.remove();
                }
            } else {
                iterator.remove();
            }
        }
    }

    /**
     * Spawn refund particle effects
     */
    private static void spawnRefundParticles(World world, EntityPlayer player) {
        for (int i = 0; i < 30; i++) {
            double angle = Math.PI * 2 * (i / 30.0);
            double px = player.posX + Math.cos(angle) * 0.8;
            double py = player.posY + 1.5;
            double pz = player.posZ + Math.sin(angle) * 0.8;

            ParticleBuilder.create(Type.SPARKLE)
                    .pos(px, py, pz)
                    .vel(0, 0.1, 0)
                    .clr(0.2f, 1.0f, 0.2f)
                    .time(25)
                    .spawn(world);
        }
    }

    /**
     * Client-side continuous particle effects for active mana loops
     */
    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        EntityPlayer player = net.minecraft.client.Minecraft.getMinecraft().player;
        if (player == null) return;

        if (activeLoops.containsKey(player.getUniqueID())) {
            World world = player.world;
            if (world.getTotalWorldTime() % 4 == 0) {
                float time = (world.getTotalWorldTime() % 80) / 40.0f;
                float angle = time * (float) Math.PI * 2;

                double px = player.posX + Math.sin(angle) * 1.2;
                double py = player.posY + 1.0 + Math.sin(angle * 2) * 0.3;
                double pz = player.posZ + Math.cos(angle) * 1.2;

                ParticleBuilder.create(Type.SPARKLE)
                        .pos(px, py, pz)
                        .vel(0, 0.02, 0)
                        .clr(0.3f, 0.6f, 1.0f)
                        .time(20)
                        .spawn(world);
            }
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
