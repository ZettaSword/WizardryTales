package astramusfate.wizardry_tales.items;

import astramusfate.wizardry_tales.registry.TalesTabs;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.constants.Tier;
import electroblob.wizardry.data.SpellGlyphData;
import electroblob.wizardry.registry.Spells;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.util.WandHelper;
import electroblob.wizardry.spell.Spell;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import javax.annotation.Nonnull;

/**
 * A one-spell device which reveals the spell's magical name when activated.
 */
public class ArtificeSphere extends SimpleCastingDevice {

    public ArtificeSphere() {
        super(Tier.ADVANCED, Element.MAGIC, "artifice_sphere");
        setUnlocalizedName("wizardry_tales:artifice_sphere");
        setCreativeTab(TalesTabs.Chants);
        setMaxStackSize(1);
        setMaxDamage(100);
    }

    @Nonnull
    @Override
    public ActionResult<ItemStack> onItemRightClick(@Nonnull World world, EntityPlayer player, @Nonnull EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        Spell spell = WandHelper.getCurrentSpell(stack);
        int manaCost = spell == Spells.none ? 0 : 10 * (1 + spell.getTier().ordinal());
        if (spell == Spells.none || getMana(stack) < manaCost || player.getCooldownTracker().hasCooldown(this)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }

        if (!world.isRemote) {
            player.sendMessage(new TextComponentString(TextFormatting.ITALIC
                    + SpellGlyphData.getGlyphName(spell, world)));
            consumeMana(stack, manaCost, player);
            player.getCooldownTracker().setCooldown(this, 40);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getSpellSlotCount(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean showSpellHUD(EntityPlayer player, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canCast(ItemStack stack, Spell spell, EntityPlayer caster, EnumHand hand, int castingTick, SpellModifiers modifiers) {
        return false;
    }

    @Override
    public boolean cast(ItemStack stack, Spell spell, EntityPlayer caster, EnumHand hand, int castingTick, SpellModifiers modifiers) {
        return false;
    }
}
