package astramusfate.wizardry_tales.items.rituals;

import astramusfate.wizardry_tales.api.Aterna;
import astramusfate.wizardry_tales.api.Thief;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.registry.TalesTabs;
import electroblob.wizardry.constants.Element;
import electroblob.wizardry.util.ParticleBuilder;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.IRarity;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Safe, server-authoritative ritual used by the new races. */
public final class RitualOfRace extends ItemRitual {
    private final String race;
    private final Item[] ingredients;

    public RitualOfRace(String itemId, String race, Element element, Item... ingredients) {
        super(itemId, element);
        this.race = Race.normalize(race);
        this.ingredients = ingredients == null ? new Item[0] : ingredients.clone();
        setCreativeTab(TalesTabs.Rituals);
    }

    @Override
    boolean canCastRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        return Tales.races.isRaceEnabled(race) && !Race.is(player, race)
                && Thief.hasItems(player, getIngredients());
    }

    @Override
    boolean castRitual(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        if (!Tales.races.isRaceEnabled(race) || Race.is(player, race)) return false;
        if (world.isRemote) return true;
        Race.set(player, race);
        BlockPos pos = player.getPosition();
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 1.0F, 0.7F);
        player.sendMessage(new net.minecraft.util.text.TextComponentString("The ritual changes you into a "
                + Race.info(race).displayName + "."));
        return true;
    }

    @Override
    void consumeRitualCost(@Nonnull World world, EntityPlayer player, @Nonnull ItemStack stack) {
        if (!world.isRemote) Thief.consumeItems(player, getIngredients());
    }

    @Override int cooldownTime() { return 1200; }
    @Override int chargeUpTime() { return 160; }
    @Override public boolean canBeTraded() { return false; }
    @Override IRarity getItemRarity() { return EnumRarity.EPIC; }

    @Override
    List<Item> getIngredients() {
        String[] names = Tales.races.ritualIngredientsFor(race);
        if (names != null) {
            List<Item> configured = new ArrayList<>();
            for (String name : names) {
                if (name == null || name.trim().isEmpty()) continue;
                try {
                    Item item = ForgeRegistries.ITEMS.getValue(new net.minecraft.util.ResourceLocation(name.trim()));
                    if (item != null) configured.add(item);
                } catch (RuntimeException ignored) { }
            }
            if (!configured.isEmpty()) return configured;
        }
        return new ArrayList<>(Arrays.asList(ingredients));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(@Nonnull ItemStack stack, @Nullable World worldIn, @Nonnull List<String> tooltip,
                               @Nonnull ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        tooltip.add(TextFormatting.GOLD + I18n.format("item.wizardry_tales:ritual.ingredients"));
        for (Item item : getIngredients()) {
            if (item != null) tooltip.add(TextFormatting.GRAY + "- " + new ItemStack(item).getDisplayName());
        }
    }
}
