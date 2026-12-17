package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Aterna;
import astramusfate.wizardry_tales.api.Tenebria;
import astramusfate.wizardry_tales.entity.construct.rituals.EntityRitualWizardTrader;
import astramusfate.wizardry_tales.registry.TalesTabs;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * The 1.4.1 Wizard Trader chant, exposed as a usable item in the modern Chants tab.
 */
public class ChantStartingTrader extends Item {

    public ChantStartingTrader() {
        setRegistryName(WizardryTales.MODID, "chant_starting_trader");
        setUnlocalizedName("wizardry_tales:chant_starting_trader");
        setCreativeTab(TalesTabs.Chants);
        setMaxStackSize(1);
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(@Nonnull World world, EntityPlayer player, @Nonnull EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        return new ActionResult<>(activate(world, player), stack);
    }

    public static EnumActionResult activate(World world, EntityPlayer player) {
        Item chant = astramusfate.wizardry_tales.registry.TalesItems.chant_starting_trader;
        if (player.getCooldownTracker().hasCooldown(chant)) return EnumActionResult.FAIL;
        if (!player.onGround) {
            if (!world.isRemote) Aterna.messageBar(player, "Stand on the ground to begin the ritual.");
            return EnumActionResult.FAIL;
        }

        if (world.isRemote) {
            ParticleBuilder.create(ParticleBuilder.Type.BEAM)
                    .pos(player.posX, world.getActualHeight(), player.posZ)
                    .target(player.posX, player.posY, player.posZ).scale(5.0F).time(20).spawn(world);
        } else {
            EntityRitualWizardTrader ritual = new EntityRitualWizardTrader(world);
            ritual.setCaster(player);
            ritual.setPosition(player.posX, player.posY, player.posZ);
            Tenebria.create(world, ritual);
            player.getCooldownTracker().setCooldown(chant, 600);
        }
        return EnumActionResult.SUCCESS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(@Nonnull ItemStack stack, @Nullable World world, @Nonnull List<String> tooltip,
                               @Nonnull ITooltipFlag flag) {
        tooltip.add(I18n.format("item.wizardry_tales:chant_starting_trader.desc"));
    }

    @Override
    public boolean hasEffect(@Nonnull ItemStack stack) {
        return true;
    }
}
