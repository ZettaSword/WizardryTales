package astramusfate.wizardry_tales.chanting;

import astramusfate.wizardry_tales.data.chanting.SpellParams;
import astramusfate.wizardry_tales.data.ChantWorker;
import astramusfate.wizardry_tales.data.ChantingPermissions;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.chanting.ChantingCodex;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import java.util.Map;
import java.util.HashMap;

/** Shared Chanting theme helpers and synchronized Second Voice effect colors. */
public final class ChantTheme {
    /** Default gold used by Chanting visuals and reset-to-default color. */
    public static final int GOLD = 0xF1A400;
    public static final float GOLD_RED = 241.0F / 255.0F;
    public static final float GOLD_GREEN = 164.0F / 255.0F;
    public static final float GOLD_BLUE = 0.0F;

    private static final Map<Integer, EntityTheme> CLIENT_ENTITY_THEMES = new HashMap<>();

    private ChantTheme() {}

    public static boolean isSecondVoiceCastActive(Entity entity) {
        return ChantWorker.isSecondVoiceCastActive(entity);
    }

    /** Optional legacy effects require both a server grant and the explicit config option. */
    public static boolean useSecondVoiceEnhancements(Entity entity, SpellParams spell) {
        EntityPlayer player = ChantingPermissions.getPlayer(entity);
        return ChantingPermissions.secondVoiceEnhancedSpellEffects(player) && spell != null && spell.secondVoice
                && ChantingPermissions.canUseSecondVoice(player);
    }

    public static boolean isClientSecondVoiceAvailable(EntityPlayer player) {
        return player != null && player.world != null && player.world.isRemote
                && ChantingCodex.isClientSecondVoiceAvailable();
    }

    public static void rememberClientEntityTheme(int entityId, int dimension, long expiresAt,
                                                 boolean secondVoiceTheme) {
        CLIENT_ENTITY_THEMES.put(entityId, new EntityTheme(dimension, expiresAt, secondVoiceTheme));
    }

    public static boolean hasSecondVoiceEntityTheme(Entity entity) {
        if (entity == null || entity.world == null || !entity.world.isRemote) return false;
        EntityTheme theme = CLIENT_ENTITY_THEMES.get(entity.getEntityId());
        if (theme == null) return false;
        if (theme.dimension != entity.world.provider.getDimension()
                || theme.expiresAt <= entity.world.getTotalWorldTime()) {
            CLIENT_ENTITY_THEMES.remove(entity.getEntityId());
            return false;
        }
        return theme.secondVoiceTheme;
    }

    private static final class EntityTheme {
        private final int dimension;
        private final long expiresAt;
        private final boolean secondVoiceTheme;

        private EntityTheme(int dimension, long expiresAt, boolean secondVoiceTheme) {
            this.dimension = dimension;
            this.expiresAt = expiresAt;
            this.secondVoiceTheme = secondVoiceTheme;
        }
    }
}
