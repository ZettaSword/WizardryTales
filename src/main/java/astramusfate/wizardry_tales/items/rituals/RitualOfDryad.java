package astramusfate.wizardry_tales.items.rituals;

import astramusfate.wizardry_tales.api.*;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.entity.construct.rituals.EntityRitualMidnightTrading;
import astramusfate.wizardry_tales.entity.construct.rituals.EntityRitualRaceDryad;
import astramusfate.wizardry_tales.events.RaceStatsListener;
import astramusfate.wizardry_tales.registry.TalesItems;
import com.google.common.collect.Lists;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeForest;
import net.minecraftforge.common.IRarity;

import javax.annotation.Nonnull;
import java.util.List;

public class RitualOfDryad extends ItemRitual {
    public RitualOfDryad(String name) {
        super(name, Element.EARTH);
    }

    @Override
    boolean canCastRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        return true;
    }

    @Override
    boolean castRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        BlockPos spellBlock = player.getPosition();
        if (world.getBiome(spellBlock) instanceof BiomeForest && Race.is(player, Race.human)) {
            EntityRitualRaceDryad entity = new EntityRitualRaceDryad(world);
            entity.lifetime = Solver.asTicks(15);
            entity.setCaster(player);
            entity.setSizeMultiplier(2);

            entity.setPositionAndRotation(spellBlock.getX() + 0.5, spellBlock.getY(),
                    spellBlock.getZ() + 0.5, player.rotationYaw, player.rotationPitch);
            if (world.isRemote) {
                ParticleBuilder.create(ParticleBuilder.Type.BEAM)
                        .pos(spellBlock.getX() + 0.5, world.getActualHeight(),
                                spellBlock.getZ() + 0.5).target(spellBlock.getX() + 0.5, spellBlock.getY(),
                                spellBlock.getZ() + 0.5).scale(9)
                        .clr(ArcaneColor.chooseOld(this.element).getRGB()).time(20).spawn(world);

                Wizard.castParticles(world, Element.EARTH, player.getPositionVector(), 18, 40);
                Arcanist.spawnLikeStar(world, spellBlock.getX() + 0.5, spellBlock.getY(),
                        spellBlock.getZ() + 0.5);
            }

            Tenebria.create(world, entity);

            world.playSound(player.posX, player.posY, player.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                    SoundCategory.PLAYERS, 0.7f, 1.0f, true);

            return true;
        }
        return false;
    }

    @Override
    void consumeRitualCost(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        // Leave it empty
    }

    @Override
    int cooldownTime() {
        return 300;
    }

    @Override
    int chargeUpTime() {
        return 80;
    }

    @Override
    public boolean canBeTraded() {
        return true;
    }

    @Override
    IRarity getItemRarity() {
        return EnumRarity.RARE;
    }

    @Override
    List<Item> getIngredients() {
        return Lists.newArrayList(TalesItems.mana_dust);
    }

}
