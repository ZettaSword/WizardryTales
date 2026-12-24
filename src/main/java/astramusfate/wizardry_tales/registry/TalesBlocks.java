package astramusfate.wizardry_tales.registry;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.blocks.BlockCandle;
import astramusfate.wizardry_tales.blocks.BlockChantFire;
import astramusfate.wizardry_tales.blocks.BlockChantLightSupport;
import astramusfate.wizardry_tales.blocks.BlockBloomingFlower;
import astramusfate.wizardry_tales.blocks.BlockConjuredAir;
import astramusfate.wizardry_tales.blocks.BlockChantRedstoneSource;
import astramusfate.wizardry_tales.blocks.BlockAntiMagicField;
import astramusfate.wizardry_tales.blocks.BlockSilentstoneOre;
import astramusfate.wizardry_tales.blocks.BlockSilentstone;
import astramusfate.wizardry_tales.blocks.tile.TileEntityBlooming;
import astramusfate.wizardry_tales.blocks.tile.TileEntityCandle;
import astramusfate.wizardry_tales.blocks.tile.TileEntityRevertingBlock;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nonnull;

@ObjectHolder(WizardryTales.MODID)
@Mod.EventBusSubscriber
public final class TalesBlocks {

    private TalesBlocks() {
    } // No instances!

    // Found a very nice way of registering things using arrays, which might make @ObjectHolder actually useful.
    // http://www.minecraftforge.net/forum/topic/49497-1112-is-using-registryevent-this-way-ok/

    // Anything set to use the material 'air' will not render, even with a TESR!

    // setSoundType should be public, but in this particular version it isn't... which is a bit of a pain.

    @Nonnull
    @SuppressWarnings("ConstantConditions")
    private static <T> T placeholder() {
        return null;
    }

    @ObjectHolder("alchemy_receptacle")
    public static final Block alchemy_receptacle = placeholder();

    @ObjectHolder("alchemy_table")
    public static final Block alchemy_table = placeholder();

    @ObjectHolder("blooming_flower")
    public static final Block blooming_flower = placeholder();

    @ObjectHolder("conjured_air")
    public static final Block conjured_air = placeholder();

    @ObjectHolder("chant_redstone_source")
    public static final Block chant_redstone_source = placeholder();

    @ObjectHolder("chant_fire")
    public static final Block chant_fire = placeholder();

    @ObjectHolder("chant_light_support")
    public static final Block chant_light_support = placeholder();

    @ObjectHolder("candle")
    public static final Block candle = placeholder();

    @ObjectHolder("silentstone_ore")
    public static final Block silentstone_ore = placeholder();
    @ObjectHolder("silentstone_block")
    public static final Block silentstone_block = placeholder();
    @ObjectHolder("silence_obelisk")
    public static final Block silence_obelisk = placeholder();
    @ObjectHolder("spatial_anchor")
    public static final Block spatial_anchor = placeholder();

    /**
     * Sets both the registry and unlocalised names of the given block, then registers it with the given registry. Use
     * this instead of {@link Block#setRegistryName(String)} and {@link Block#setUnlocalizedName(String)} during
     * construction, for convenience and consistency.
     *
     * @param name  The name of the block, without the mod ID or the .name stuff. The registry name will be
     *              {@code ebwizardry:[name]}. The unlocalised name will be {@code tile.ebwizardry:[name].name}.
     * @param block The block to register.
     */
    public static void registerBlock(IForgeRegistry<Block> registry, String name, Block block) {
        block.setRegistryName(WizardryTales.MODID, name);
        block.setUnlocalizedName(WizardryTales.MODID + ":" + name);
        registry.register(block);
    }

    @SubscribeEvent
    public static void registerTalesBlocks(RegistryEvent.Register<Block> event) {
        IForgeRegistry<Block> reg = event.getRegistry();
        //BlockBookshelf.initBookProperties();

        //registerBlock("alchemy_receptacle", new BlockAlchemyReceptacle());
        //registerBlock("alchemy_table", new BlockAlchemyTable());
        registerBlock(reg, "blooming_flower", new BlockBloomingFlower(Material.PLANTS));
        registerBlock(reg, "conjured_air", new BlockConjuredAir());
        registerBlock(reg, "chant_redstone_source", new BlockChantRedstoneSource());
        // Internal fire state: no ItemBlock is registered for this block.
        registerBlock(reg, "chant_fire", new BlockChantFire());
        // Invisible temporary light points extend one visible Chanting light source.
        registerBlock(reg, "chant_light_support", new BlockChantLightSupport());
        registerBlock(reg, "candle", new BlockCandle());
        registerBlock(reg, "silentstone_ore", new BlockSilentstoneOre());
        registerBlock(reg, "silentstone_block", new BlockSilentstone().setCreativeTab(TalesTabs.Items));
        registerBlock(reg, "silence_obelisk", new BlockAntiMagicField(6.0F, 12.0F));
        registerBlock(reg, "spatial_anchor", new BlockAntiMagicField(5.0F, 10.0F));
    }

    @SideOnly(Side.CLIENT)
    public static void initRenders() {
        setRender(blooming_flower);
        setRender(candle);
        setRender(silentstone_ore);
        setRender(silentstone_block);
        setRender(silence_obelisk);
        setRender(spatial_anchor);
    }

    @SideOnly(Side.CLIENT)
    private static void setRender(Block block) {
        if (block.getRegistryName() != null) {
            Minecraft.getMinecraft().getRenderItem().getItemModelMesher().register(
                    Item.getItemFromBlock(block), 0, new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
    }

    /**
     * Called from the preInit method in the main mod class to register all the tile entities.
     */
    public static void registerTileEntities() {
        GameRegistry.registerTileEntity(TileEntityBlooming.class, new ResourceLocation(WizardryTales.MODID, "blooming_flower"));
        GameRegistry.registerTileEntity(TileEntityCandle.class, new ResourceLocation(WizardryTales.MODID, "candle"));
        GameRegistry.registerTileEntity(TileEntityRevertingBlock.class, new ResourceLocation(WizardryTales.MODID, "reverting_tile"));
        GameRegistry.registerTileEntity(astramusfate.wizardry_tales.blocks.tile.TileEntityAntiMagicField.class,
                new ResourceLocation(WizardryTales.MODID, "anti_magic_field"));
        //GameRegistry.registerTileEntity(TileEntityAlchemyReceptacle.class, 		new ResourceLocation(WizardryTales.MODID, "alchemy_receptacle"));
        //GameRegistry.registerTileEntity(TileEntityAlchemyTable.class, 	new ResourceLocation(WizardryTales.MODID, "alchemy_table"));
    }
}
