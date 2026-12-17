package astramusfate.wizardry_tales.items.rituals;

import astramusfate.wizardry_tales.api.Thief;
import astramusfate.wizardry_tales.api.Wizard;
import astramusfate.wizardry_tales.api.wizardry.ArcaneColor;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.events.RaceStatsListener;
import astramusfate.wizardry_tales.registry.TalesItems;
import com.google.common.collect.Lists;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.registry.WizardrySounds;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.IRarity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.ArrayList;

public class RitualOfLust extends ItemRitual {
    public RitualOfLust(String name) {
        super(name, Element.NECROMANCY);
    }

    @Override
    boolean canCastRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        return Tales.races.isRaceEnabled(Race.vampire) && !Race.is(player, Race.vampire)
                && Thief.hasItems(player, getIngredients());
    }

    @Override
    boolean castRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        BlockPos spellBlock = player.getPosition();
        if (!Race.is(player, Race.vampire) && Tales.races.isRaceEnabled(Race.vampire)) {
            if (!world.isRemote) Race.set(player, Race.vampire);
            if (player instanceof EntityPlayerMP) {
                RaceStatsListener.tick(player);
            }
            if (world.isRemote) {
                ParticleBuilder.create(ParticleBuilder.Type.BEAM)
                        .pos(spellBlock.getX() + 0.5, world.getActualHeight(),
                                spellBlock.getZ() + 0.5).target(spellBlock.getX() + 0.5, spellBlock.getY(),
                                spellBlock.getZ() + 0.5).scale(9)
                        .clr(ArcaneColor.chooseOld(this.element).getRGB()).time(20).spawn(world);

                Wizard.castParticles(world, Element.NECROMANCY, player.getPositionVector(), 18, 40);
            }

            Wizard.conjureCircle(world, this.element.func_176610_l(), player.getPositionVector(), 4F);

            world.playSound(player.posX, player.posY, player.posZ, WizardrySounds.ENTITY_ZOMBIE_SPAWNER_SPAWN,
                    SoundCategory.PLAYERS, 0.7f, 1.0f, true);

            return true;
        }
        return false;
    }

    @Override
    void consumeRitualCost(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        Thief.consumeItems(player, getIngredients());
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
        String[] configuredNames = Tales.races.vampireRitualIngredients;
        if (configuredNames != null) {
            List<Item> configured = new ArrayList<>();
            for (String name : configuredNames) {
                if (name == null || name.trim().isEmpty()) continue;
                try {
                    Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(
                            new net.minecraft.util.ResourceLocation(name.trim()));
                    if (item != null) configured.add(item);
                } catch (RuntimeException ignored) { }
            }
            if (!configured.isEmpty()) return configured;
        }
        return Lists.newArrayList(Items.GLASS_BOTTLE, Items.DYE, Items.GHAST_TEAR, Items.ENDER_PEARL);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(@Nonnull ItemStack stack, World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        tooltip.add(TextFormatting.GOLD + I18n.format("item.wizardry_tales:ritual.ingredients"));
        for (Item item : getIngredients()) {
            if (item != null) tooltip.add(TextFormatting.GRAY + "- " + new ItemStack(item).getDisplayName());
        }
    }

}
