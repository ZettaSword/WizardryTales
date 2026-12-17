package astramusfate.wizardry_tales.registry;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.data.Tales;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nonnull;

/** Potion forms for the Silence status effect. */
@GameRegistry.ObjectHolder(WizardryTales.MODID)
@Mod.EventBusSubscriber
public final class TalesPotionTypes {
    @Nonnull
    @SuppressWarnings("ConstantConditions")
    private static <T> T placeholder() { return null; }

    @GameRegistry.ObjectHolder("silence")
    public static final PotionType silence = placeholder();

    private TalesPotionTypes() { }

    @SubscribeEvent
    public static void register(RegistryEvent.Register<PotionType> event) {
        // ObjectHolder fields are not guaranteed to be injected while sibling
        // registry events are being dispatched. Resolve the already-registered
        // potion directly so the PotionType never contains an effect with a
        // null potion (Extra Alchemy serializes all PotionTypes when its tab opens).
        Potion silencePotion = ForgeRegistries.POTIONS.getValue(
                new ResourceLocation(WizardryTales.MODID, "silence"));
        if (silencePotion == null) {
            if (WizardryTales.log != null) {
                WizardryTales.log.error("Could not register the Silence potion type: wizardry_tales:silence is missing from the potion registry.");
            }
            return;
        }

        PotionEffect effect = new PotionEffect(silencePotion,
                Math.max(20, Tales.chanting.silencePotionDuration));
        event.getRegistry().register(new PotionType("silence", effect)
                .setRegistryName(WizardryTales.MODID, "silence"));
    }
}
