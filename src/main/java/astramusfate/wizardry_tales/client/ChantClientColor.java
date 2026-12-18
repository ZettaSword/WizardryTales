package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.entity.construct.EntityMagicCircle;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleArray;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleAreaOnceCast;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityCircleWords;
import astramusfate.wizardry_tales.entity.construct.sigils.chanting.EntityZoneArray;
import org.lwjgl.opengl.GL11;

/** Shared local color choice for Chanting renderers. It is cosmetic and never synchronized as gameplay state. */
public final class ChantClientColor {
    private ChantClientColor() { }

    public static int getRgb() {
        VoiceChantSettings.load();
        return VoiceChantSettings.chantColor & 0xFFFFFF;
    }

    public static float red() { return ((getRgb() >> 16) & 255) / 255.0F; }
    public static float green() { return ((getRgb() >> 8) & 255) / 255.0F; }
    public static float blue() { return (getRgb() & 255) / 255.0F; }

    public static float[] components() {
        int rgb = getRgb();
        return new float[]{((rgb >> 16) & 255) / 255.0F,
                ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F};
    }

    /** Replaces the texture's baked amber RGB with the current GL color while retaining its alpha mask. */
    public static void beginCircleTextureTint() {
        GL11.glPushAttrib(GL11.GL_TEXTURE_BIT);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, 0x8570); // GL_COMBINE
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8571, 0x1E01); // GL_COMBINE_RGB = GL_REPLACE
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8580, 0x8577); // GL_SOURCE0_RGB = GL_PRIMARY_COLOR
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8590, 0x0300); // GL_OPERAND0_RGB = GL_SRC_COLOR
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8572, 0x2100); // GL_COMBINE_ALPHA = GL_MODULATE
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8588, GL11.GL_TEXTURE);
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8598, 0x0302); // GL_OPERAND0_ALPHA = GL_SRC_ALPHA
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8589, 0x8577); // GL_SOURCE1_ALPHA = GL_PRIMARY_COLOR
        GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, 0x8599, 0x0302); // GL_OPERAND1_ALPHA = GL_SRC_ALPHA
    }

    public static void endCircleTextureTint() {
        GL11.glPopAttrib();
    }

    /** Tint Chanting's neutral construct circles, without recoloring elemental Wizardry circles. */
    public static boolean shouldTintMagicCircle(EntityMagicCircle entity) {
        if (entity == null) return false;
        String location = entity.getLocation();
        if (entity.hasSecondVoiceTheme() || entity instanceof EntityCircleWords) return true;

        // A Chanting power such as Freeze can select a real elemental texture.
        // Keep that texture's own colors; only tint Chanting's neutral circles.
        if (entity.hasChantingVisual()
                && ("magic".equals(location) || "construct".equals(location))) return true;

        if ("construct".equals(location)
                && (entity instanceof EntityZoneArray || entity instanceof EntityCircleAreaOnceCast)) {
            return true;
        }

        // A Chanting shape array uses the magic texture/location for its
        // default element. Let the player's chosen Chanting tint color it,
        // while preserving explicit elemental colors on elemental arrays.
        return entity instanceof EntityCircleArray
                && ("magic".equals(location) || "construct".equals(location));
    }
}
