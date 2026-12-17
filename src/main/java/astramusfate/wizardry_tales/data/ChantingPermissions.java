package astramusfate.wizardry_tales.data;

import astramusfate.wizardry_tales.chanting.ChantingCodex;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldServer;

/** Server-authoritative checks for administrator-granted Chanting permissions. */
public final class ChantingPermissions {
    private ChantingPermissions() {}

    public static boolean hasSecondVoiceGrant(EntityPlayer player) {
        if (player == null || player.world == null) return false;
        if (player.world.isRemote) return ChantingCodex.hasClientSecondVoiceGrant();
        if (!(player.world instanceof WorldServer)) return false;
        ChantingPermissionData data = ChantingPermissionData.get(
                ((WorldServer) player.world).getMinecraftServer());
        return data != null && data.hasSecondVoice(player.getUniqueID());
    }

    public static boolean canUseSecondVoice(EntityPlayer player) {
        if (player == null) return false;
        if (player.world != null && player.world.isRemote) {
            return ChantingCodex.isClientSecondVoiceAvailable();
        }
        return Tales.chanting.enableSecondVoice && hasSecondVoiceGrant(player);
    }

    public static boolean secondVoiceInfiniteManaEnabled(EntityPlayer player) {
        return player != null && player.world != null && player.world.isRemote
                ? ChantingCodex.isClientSecondVoiceInfiniteMana() : Tales.chanting.secondVoiceInfiniteMana;
    }

    public static boolean secondVoiceIgnoreStrain(EntityPlayer player) {
        return player != null && player.world != null && player.world.isRemote
                ? ChantingCodex.doesClientSecondVoiceIgnoreStrain() : Tales.chanting.secondVoiceIgnoreStrain;
    }

    public static boolean secondVoiceIgnoreSkillRequirements(EntityPlayer player) {
        return player != null && player.world != null && player.world.isRemote
                ? ChantingCodex.doesClientSecondVoiceIgnoreSkillRequirements()
                : Tales.chanting.secondVoiceIgnoreSkillRequirements;
    }

    public static boolean secondVoiceEnhancedSpellEffects(EntityPlayer player) {
        return player != null && player.world != null && player.world.isRemote
                ? ChantingCodex.hasClientSecondVoiceEnhancedSpellEffects()
                : Tales.chanting.secondVoiceEnhancedSpellEffects;
    }

    public static boolean hasFullSkillTreeGrant(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote
                || !(player.world instanceof WorldServer)) return false;
        ChantingPermissionData data = ChantingPermissionData.get(
                ((WorldServer) player.world).getMinecraftServer());
        return data != null && data.hasFullSkillTree(player.getUniqueID());
    }

    public static boolean isAuthorizedSecondVoiceCast(EntityPlayer player, boolean phrasePresent) {
        return phrasePresent && canUseSecondVoice(player);
    }

    public static EntityPlayer getPlayer(Entity entity) {
        if (entity instanceof EntityPlayer) return (EntityPlayer) entity;
        if (entity instanceof astramusfate.wizardry_tales.entity.projectile.EntityCustomArrow) {
            EntityLivingBase caster = ((astramusfate.wizardry_tales.entity.projectile.EntityCustomArrow) entity).getCaster();
            return caster instanceof EntityPlayer ? (EntityPlayer) caster : null;
        }
        if (entity instanceof EntityLivingBase) return null;
        if (entity instanceof astramusfate.wizardry_tales.entity.construct.EntityMagic) {
            EntityLivingBase caster = ((astramusfate.wizardry_tales.entity.construct.EntityMagic) entity).getCaster();
            return caster instanceof EntityPlayer ? (EntityPlayer) caster : null;
        }
        return null;
    }

    public static String denialMessage(EntityPlayer player) {
        if (!Tales.chanting.enableSecondVoice) return "Second Voice is disabled by this server.";
        return "You have not been granted Second Voice by this server.";
    }
}
