package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.cap.ISoul;
import astramusfate.wizardry_tales.data.cap.Mana;
import electroblob.wizardry.Wizardry;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class RacesEvents {

    @SubscribeEvent
    public static void onRaceTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = event.player;
        ISoul soul = Mana.getSoul(player);
        if (soul == null) return;
        String race = soul.getRace();
        switch (race) {
            case "slime":
                player.fallDistance = 0.0F;
                if (player.isSneaking()) {
                    player.getEntityData().setDouble("raceFall", 0.0F);
                }

                if (!player.onGround) {
                    player.getEntityData().setDouble("raceFall", player.motionY * -1.0F);
                } else {
                    if (player.getEntityData().hasKey("raceFall") && player.getEntityData().getDouble("raceFall") > 0.25F) {
                        player.setVelocity(player.motionX, player.getEntityData().getDouble("raceFall") * 0.75F,
                                player.motionZ);
                        player.velocityChanged = true;
                    }
                }
                break;

            case "angel":
                if (soul.getMode() != 0) {
                    if (!player.isInWater() && !player.isInLava() && !player.isElytraFlying()) {
                        float speed = 0.5F;
                        float acceleration = 0.05F;

                        // The division thingy checks if the look direction is the opposite way to the velocity. If this is the
                        // case then the velocity should be added regardless of the player's current speed.
                        if ((Math.abs(player.motionX) < speed || player.motionX / player.getLookVec().x < 0)
                                && (Math.abs(player.motionZ) < speed || player.motionZ / player.getLookVec().z < 0)) {
                            player.addVelocity(player.getLookVec().x * acceleration, 0, player.getLookVec().z * acceleration);
                        }

                        // y velocity is handled separately to stop the player from falling from the sky when they reach maximum
                        // horizontal speed.
                        if (Math.abs(player.motionY) < speed || player.motionY / player.getLookVec().y < 0) {
                            player.motionY += player.getLookVec().y * acceleration + 0.075;
                        }

                        if (!Wizardry.settings.replaceVanillaFallDamage) player.fallDistance = 0.0f;
                    }
                }
                break;
        }
    }
}
