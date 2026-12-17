package astramusfate.wizardry_tales.items.artefacts;

import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.items.TalesArtefact;
import astramusfate.wizardry_tales.registry.TalesTabs;
import electroblob.wizardry.entity.living.ISummonedCreature;
import electroblob.wizardry.registry.WizardryItems;
import electroblob.wizardry.util.EntityUtils;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Artefact that empowers summons to use magic attacks from magical weapons.
 * When a player has this artefact in their inventory, all their summons gain the ability
 * to trigger magic attacks from weapons they wield.
 */
@Mod.EventBusSubscriber
public class SummonEmpowermentArtefact extends TalesArtefact {

    /**
     * NBT key for tracking if summon empowerment is active
     */
    public static final String NBT_EMPOWERMENT_KEY = "summon_empowerment";

    public SummonEmpowermentArtefact() {
        super("summon_empowerment", net.minecraft.item.EnumRarity.RARE, electroblob.wizardry.item.ItemArtefact.Type.CHARM);
        setMaxStackSize(1);
        setCreativeTab(TalesTabs.Items);
        setMaxDamage(0);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);

        if (!world.isRemote) {
            if (!stack.hasTagCompound()) {
                stack.getOrCreateSubCompound("artefact");
            }

            boolean currentlyActive = stack.getSubCompound("artefact").getBoolean(NBT_EMPOWERMENT_KEY);
            stack.getSubCompound("artefact").setBoolean(NBT_EMPOWERMENT_KEY, !currentlyActive);

            TextComponentTranslation message = new TextComponentTranslation(
                    "item.wizardry_tales:summon_empowerment." + (!currentlyActive ? "activated" : "deactivated"));
            message.getStyle().setColor(!currentlyActive ? TextFormatting.GREEN : TextFormatting.RED);
            player.sendStatusMessage(message, true);
        }

        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    /**
     * Check if the given player has an active summon empowerment artefact
     */
    public static boolean hasActiveSummonEmpowerment(EntityPlayer player) {
        if (player == null) return false;

        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack.getItem() instanceof SummonEmpowermentArtefact) {
                if (stack.hasTagCompound() && stack.getSubCompound("artefact") != null) {
                    return stack.getSubCompound("artefact").getBoolean(NBT_EMPOWERMENT_KEY);
                }
            }
        }
        return false;
    }

    /**
     * Event handler that enables magic attacks for empowered summons
     */
    @SubscribeEvent
    public static void onSummonAttack(LivingAttackEvent event) {
        if (event.getSource().getTrueSource() instanceof ISummonedCreature) {
            ISummonedCreature summon = (ISummonedCreature) event.getSource().getTrueSource();
            EntityLivingBase summonEntity = (EntityLivingBase) summon;

            EntityLivingBase owner = summon.getCaster();
            if (owner instanceof EntityPlayer && hasActiveSummonEmpowerment((EntityPlayer) owner)) {

                ItemStack weapon = summonEntity.getHeldItemMainhand();
                if (weapon.isEmpty()) {
                    weapon = summonEntity.getHeldItemOffhand();
                }

                if (!weapon.isEmpty() && weapon.getItem() instanceof astramusfate.wizardry_tales.items.MagicWeapon) {
                    astramusfate.wizardry_tales.items.MagicWeapon magicWeapon =
                            (astramusfate.wizardry_tales.items.MagicWeapon) weapon.getItem();

                    magicWeapon.magicAttack(summonEntity.world, weapon, summonEntity, event.getEntityLiving());
                }
            }
        }
    }
}
