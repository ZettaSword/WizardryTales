package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.WizardryTales;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.entity.monster.EntityVex;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Renders Frozen Echo's server-side lure as a client-side copy of its caster.
 */
@Mod.EventBusSubscriber(modid = WizardryTales.MODID, value = Side.CLIENT)
public final class FrozenEchoRenderer {

    private static final Map<EntityVex, EntityOtherPlayerMP> CLONES = new WeakHashMap<>();

    private FrozenEchoRenderer() {
    }

    @SubscribeEvent
    public static void onRenderPre(RenderLivingEvent.Pre<?> event) {
        if (!(event.getEntity() instanceof EntityVex)) return;
        EntityVex echo = (EntityVex) event.getEntity();
        String suffix = "'s Ice Echo";
        String customName = echo.getCustomNameTag();
        if (customName == null || !customName.endsWith(suffix)) return;
        String profileName = customName.substring(0, customName.length() - suffix.length());

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null) return;

        try {
            EntityPlayer caster = minecraft.world.getPlayerEntityByName(profileName);
            if (caster == null) return;
            UUID profileId = caster.getUniqueID();
            EntityOtherPlayerMP clone = CLONES.get(echo);
            if (clone == null || !clone.getUniqueID().equals(profileId)) {
                clone = new EntityOtherPlayerMP(minecraft.world, new GameProfile(profileId, profileName));
                CLONES.put(echo, clone);
            }

            clone.setPositionAndRotation(echo.posX, echo.posY, echo.posZ, echo.rotationYaw, echo.rotationPitch);
            clone.prevRotationYaw = echo.prevRotationYaw;
            clone.rotationYawHead = echo.rotationYawHead;
            clone.prevRotationYawHead = echo.prevRotationYawHead;
            clone.renderYawOffset = echo.renderYawOffset;
            clone.prevRenderYawOffset = echo.prevRenderYawOffset;
            clone.limbSwing = echo.limbSwing;
            clone.limbSwingAmount = echo.limbSwingAmount;
            clone.prevLimbSwingAmount = echo.prevLimbSwingAmount;

            event.setCanceled(true);
            minecraft.getRenderManager().renderEntity(clone, event.getX(), event.getY(), event.getZ(),
                    echo.rotationYaw, event.getPartialRenderTick(), false);
        } catch (RuntimeException exception) {
            event.setCanceled(false);
            WizardryTales.log.warn("Could not render Frozen Echo as its caster", exception);
        }
    }
}
