package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Sacrifices five hearts, stores damage received for 30 seconds, then heals half of it.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class DeathsPact extends Spell {

    private static final float HEALTH_SACRIFICE = 10.0f;
    private static final float HEAL_FRACTION = 0.5f;
    private static final Map<UUID, PactData> ACTIVE_PACTS = new HashMap<>();

    private static final class PactData {
        private float damageStored;
        private final long expiresAt;

        private PactData(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    public DeathsPact() {
        super(WizardryTales.MODID, "deaths_pact", SpellActions.POINT, false);
        this.addProperties(DURATION);
        this.soundValues(1.0f, 0.8f, 0.3f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)
                || !SpellErrorHandler.validatePlayer(caster, this)) return false;

        if (world.isRemote) {
            spawnParticles(world, caster);
            return true;
        }

        UUID id = caster.getUniqueID();
        int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, DURATION, 600.0f)
                * SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));
        duration = Math.max(200, Math.min(duration, 2400));

        synchronized (ACTIVE_PACTS) {
            if (ACTIVE_PACTS.containsKey(id) || caster.getHealth() <= HEALTH_SACRIFICE + 2.0f) {
                caster.sendMessage(new TextComponentString(TextFormatting.RED
                        + "Death's Pact needs at least six hearts and cannot be active twice."));
                return false;
            }
            caster.setHealth(caster.getHealth() - HEALTH_SACRIFICE);
            ACTIVE_PACTS.put(id, new PactData(world.getTotalWorldTime() + duration));
        }

        caster.sendMessage(new TextComponentString(TextFormatting.DARK_PURPLE
                + "You sacrifice 5 hearts. Half the damage you take over the next "
                + (duration / 20) + " seconds will be restored when the pact ends."));
        world.playSound(null, caster.posX, caster.posY, caster.posZ,
                SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 0.8F, 0.5F);
        this.playSound(world, caster, ticksInUse, -1, modifiers);
        return true;
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent event) {
        if (event.getEntityLiving().world.isRemote || !(event.getEntityLiving() instanceof EntityPlayer)
                || event.getAmount() <= 0.0f) return;

        EntityPlayer player = (EntityPlayer) event.getEntityLiving();
        synchronized (ACTIVE_PACTS) {
            PactData pact = ACTIVE_PACTS.get(player.getUniqueID());
            if (pact != null && player.world.getTotalWorldTime() < pact.expiresAt) {
                pact.damageStored += event.getAmount();
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        synchronized (ACTIVE_PACTS) {
            Iterator<Map.Entry<UUID, PactData>> iterator = ACTIVE_PACTS.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, PactData> entry = iterator.next();
                EntityPlayer player = findOnlinePlayer(entry.getKey());
                if (player == null || player.world.getTotalWorldTime() < entry.getValue().expiresAt) continue;

                float heal = entry.getValue().damageStored * HEAL_FRACTION;
                heal = Math.min(heal, player.getMaxHealth() - player.getHealth());
                if (heal > 0.0f && player.isEntityAlive()) {
                    player.heal(heal);
                    player.sendMessage(new TextComponentString(TextFormatting.GREEN
                            + "Death's Pact restores " + String.format(java.util.Locale.ROOT, "%.1f", heal / 2.0f)
                            + " hearts."));
                    player.world.playSound(null, player.posX, player.posY, player.posZ,
                            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0f, 1.2f);
                }
                iterator.remove();
            }
        }
    }

    private static EntityPlayer findOnlinePlayer(UUID id) {
        for (World world : net.minecraftforge.common.DimensionManager.getWorlds()) {
            EntityPlayer player = world.getPlayerEntityByUUID(id);
            if (player != null) return player;
        }
        return null;
    }

    private static void spawnParticles(World world, EntityPlayer caster) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI * 2.0 / 24.0;
            double radius = 0.8 + world.rand.nextDouble() * 0.7;
            ParticleBuilder.create(Type.DARK_MAGIC)
                    .pos(caster.posX + Math.cos(angle) * radius,
                            caster.posY + world.rand.nextDouble() * caster.height,
                            caster.posZ + Math.sin(angle) * radius)
                    .vel(-Math.cos(angle) * 0.04, 0.03, -Math.sin(angle) * 0.04)
                    .clr(0.15f, 0.0f, 0.0f)
                    .time(40)
                    .spawn(world);
        }
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }
}
