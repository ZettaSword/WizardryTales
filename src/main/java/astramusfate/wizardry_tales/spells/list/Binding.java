package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.registry.TalesItems;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.SpellModifiers;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nonnull;

@Mod.EventBusSubscriber(modid = WizardryTales.MODID)
public class Binding extends Spell {

    private static final String OWNER_UUID = "wizardry_tales:bound_owner_uuid";

    public Binding() {
        super(WizardryTales.MODID, "binding", SpellActions.IMBUE, false);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        ItemStack bind = getItemToBind(caster, hand);
        if (bind.isEmpty() || isBound(bind)) return false;

        if (!world.isRemote) {
            NBTTagCompound tag = bind.hasTagCompound() ? bind.getTagCompound().copy() : new NBTTagCompound();
            tag.setString(OWNER_UUID, caster.getUniqueID().toString());
            tag.setString("owner", caster.getName());
            bind.setTagCompound(tag);
        } else {
            spawnBindingParticles(world, caster);
        }
        return true;
    }

    @Override
    public boolean cast(World world, EntityLiving caster, EnumHand hand, int ticksInUse, EntityLivingBase target, SpellModifiers modifiers) {
        if (caster != null) {
            ItemStack bind = getItemToBind(caster, hand);
            if (bind.isEmpty() || isBound(bind)) return false;
            if (!world.isRemote) {
                NBTTagCompound tag = bind.hasTagCompound() ? bind.getTagCompound().copy() : new NBTTagCompound();
                tag.setString(OWNER_UUID, caster.getUniqueID().toString());
                tag.setString("owner", caster.getName());
                bind.setTagCompound(tag);
            } else {
                spawnBindingParticles(world, caster);
            }
            return true;
        }
        return false;
    }

    private static ItemStack getItemToBind(EntityLivingBase caster, EnumHand castingHand) {
        ItemStack otherHand = caster.getHeldItem(revertHand(castingHand));
        return otherHand.isEmpty() ? caster.getHeldItem(castingHand) : otherHand;
    }

    private static boolean isBound(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && (tag.hasKey(OWNER_UUID) || tag.hasKey("owner"));
    }

    private static boolean mayUse(EntityPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return true;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return true;
        if (tag.hasKey(OWNER_UUID)) {
            return player.getUniqueID().toString().equals(tag.getString(OWNER_UUID));
        }
        // Compatibility with items bound by earlier builds, which stored only the name.
        return !tag.hasKey("owner") || player.getName().equalsIgnoreCase(tag.getString("owner"));
    }

    private static void checkInteraction(PlayerInteractEvent event, ItemStack stack) {
        if (!mayUse(event.getEntityPlayer(), stack) && event.isCancelable()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        checkInteraction(event, event.getItemStack());
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        checkInteraction(event, event.getItemStack());
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        checkInteraction(event, event.getItemStack());
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        checkInteraction(event, event.getItemStack());
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!mayUse(event.getEntityPlayer(), event.getEntityPlayer().getHeldItemMainhand())) {
            event.setCanceled(true);
        }
    }

    private static void spawnBindingParticles(World world, EntityLivingBase caster) {
        for (int i = 0; i < 15; i++) {
            double x = caster.posX + Solver.randFloat(-1.5f, 1.5f);
            double y = caster.posY + caster.getEyeHeight() + Solver.randFloat(-1.5f, -1.25f);
            double z = caster.posZ + Solver.randFloat(-1.5f, 1.5f);
            ParticleBuilder.create(ParticleBuilder.Type.SPARKLE).pos(x, y, z).vel(0, -0.1, 0)
                    .time(15).clr(0xFFD700).spawn(world);
        }
    }

    public static EnumHand revertHand(EnumHand hand) {
        return hand == EnumHand.MAIN_HAND ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
    }

    @Nonnull
    public NBTTagCompound getTagSafe(ItemStack stack) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        assert stack.getTagCompound() != null;
        return stack.getTagCompound().copy();
    }

    @Override
    public boolean applicableForItem(Item item) {
        return item == TalesItems.tales_book || item == TalesItems.tales_scroll;
    }
}
