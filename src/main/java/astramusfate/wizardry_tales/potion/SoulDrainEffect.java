package astramusfate.wizardry_tales.potion;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.classes.ITemporaryBlock;
import astramusfate.wizardry_tales.registry.TalesBlocks;
import electroblob.wizardry.potion.PotionMagicEffect;
import electroblob.wizardry.util.BlockUtils;
import electroblob.wizardry.util.EntityUtils;
import electroblob.wizardry.util.MagicDamage;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.awt.*;
import java.util.List;

public class SoulDrainEffect extends PotionMagicEffect {
    public SoulDrainEffect() {
        super(true,
                Color.RED.getRGB(), new ResourceLocation(WizardryTales.MODID, "textures/potions/soul_drain.png"));
        this.setPotionName("potion." + WizardryTales.MODID + ":soul_drain");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return Solver.doEvery(duration, 5);
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.getHealth() - 2 * amplifier > 0)
            EntityUtils.attackEntityWithoutKnockback(entity, MagicDamage.causeDirectMagicDamage(null, MagicDamage.DamageType.WITHER), 2 * amplifier);
    }


}
