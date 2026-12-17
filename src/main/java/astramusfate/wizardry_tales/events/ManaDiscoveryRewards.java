package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import electroblob.wizardry.data.WizardData;
import electroblob.wizardry.event.DiscoverSpellEvent;
import electroblob.wizardry.spell.None;
import electroblob.wizardry.spell.Spell;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;

/** Awards a small, persistent max-mana increase when players discover magic. */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public final class ManaDiscoveryRewards {
    private static final String SPELLS_KEY = "wizardry_tales_discovered_spell_mana_rewards";
    private static final String CHANTS_KEY = "wizardry_tales_discovered_chant_mana_rewards";

    private ManaDiscoveryRewards() {}

    @SubscribeEvent
    public static void onSpellDiscovered(DiscoverSpellEvent event) {
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP)) return;
        if (!canAward(event.getEntityPlayer())) return;
        Spell spell = event.getSpell();
        if (spell == null || spell instanceof None || spell.getRegistryName() == null) return;

        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        NBTTagCompound persisted = getPersistedData(player);
        Set<String> known = readSet(persisted, SPELLS_KEY);
        String spellId = spell.getRegistryName().toString();

        // The discovery event may be posted after WizardData has already added this spell.
        // On first use, mark the other known spells as old and reward this newly discovered one.
        if (!persisted.hasKey(SPELLS_KEY, 9)) {
            WizardData wizardData = WizardData.get(player);
            if (wizardData != null && wizardData.spellsDiscovered != null) {
                for (Spell discovered : wizardData.spellsDiscovered) {
                    if (discovered != null && discovered.getRegistryName() != null) {
                        String id = discovered.getRegistryName().toString();
                        if (!spellId.equals(id)) known.add(id);
                    }
                }
            }
        }

        if (!known.add(spellId)) return;
        writeSet(persisted, SPELLS_KEY, known);
        award(player, Tales.mp.spell_discovery_mana);
    }

    /** Fallback for spell discoveries made by integrations that update WizardData without posting its event. */
    public static void trackDiscoveredSpells(EntityPlayerMP player) {
        if (!canAward(player)) return;
        WizardData wizardData = WizardData.get(player);
        if (wizardData == null || wizardData.spellsDiscovered == null) return;

        NBTTagCompound persisted = getPersistedData(player);
        if (!persisted.hasKey(SPELLS_KEY, 9)) {
            Set<String> existing = new HashSet<>();
            for (Spell spell : wizardData.spellsDiscovered) {
                if (spell != null && !(spell instanceof None) && spell.getRegistryName() != null) {
                    existing.add(spell.getRegistryName().toString());
                }
            }
            writeSet(persisted, SPELLS_KEY, existing);
            return;
        }

        Set<String> known = readSet(persisted, SPELLS_KEY);
        boolean changed = false;
        for (Spell spell : wizardData.spellsDiscovered) {
            if (spell == null || spell instanceof None || spell.getRegistryName() == null) continue;
            if (known.add(spell.getRegistryName().toString())) {
                changed = true;
                award(player, Tales.mp.spell_discovery_mana);
            }
        }
        if (changed) writeSet(persisted, SPELLS_KEY, known);
    }

    public static void recordChantDiscovery(EntityPlayer player, String featureId) {
        if (featureId == null || featureId.isEmpty() || !canAward(player)) return;
        NBTTagCompound persisted = getPersistedData(player);
        Set<String> known = readSet(persisted, CHANTS_KEY);
        if (!known.add(featureId)) return;
        writeSet(persisted, CHANTS_KEY, known);
        award(player, Tales.mp.chant_discovery_mana);
    }

    public static void copyOnClone(EntityPlayer oldPlayer, EntityPlayer newPlayer) {
        NBTTagCompound oldRoot = oldPlayer.getEntityData();
        if (!oldRoot.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) return;
        NBTTagCompound oldPersisted = oldRoot.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!oldPersisted.hasKey(SPELLS_KEY, 9) && !oldPersisted.hasKey(CHANTS_KEY, 9)) return;

        NBTTagCompound newPersisted = getPersistedData(newPlayer);
        if (oldPersisted.hasKey(SPELLS_KEY, 9)) {
            newPersisted.setTag(SPELLS_KEY, oldPersisted.getTagList(SPELLS_KEY, 8).copy());
        }
        if (oldPersisted.hasKey(CHANTS_KEY, 9)) {
            newPersisted.setTag(CHANTS_KEY, oldPersisted.getTagList(CHANTS_KEY, 8).copy());
        }
    }

    private static boolean canAward(EntityPlayer player) {
        return player instanceof EntityPlayerMP && !player.world.isRemote
                && Tales.mp.manaPool && !WizardryTales.hasPlayerMana;
    }

    private static void award(EntityPlayer player, double amount) {
        if (!canAward(player) || amount <= 0.0D) return;
        ISoul soul = Mana.getSoul(player);
        if (soul != null) soul.addMaxMana(player, amount);
    }

    private static NBTTagCompound getPersistedData(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        }
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    private static Set<String> readSet(NBTTagCompound data, String key) {
        Set<String> values = new HashSet<>();
        if (!data.hasKey(key, 9)) return values;
        NBTTagList list = data.getTagList(key, 8);
        for (int i = 0; i < list.tagCount(); i++) values.add(list.getStringTagAt(i));
        return values;
    }

    private static void writeSet(NBTTagCompound data, String key, Set<String> values) {
        NBTTagList list = new NBTTagList();
        for (String value : values) list.appendTag(new NBTTagString(value));
        data.setTag(key, list);
    }
}
