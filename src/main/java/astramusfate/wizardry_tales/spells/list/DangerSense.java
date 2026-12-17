package astramusfate.wizardry_tales.spells.list;

import astramusfate.wizardry_tales.WizardryTales;
import astramusfate.wizardry_tales.spells.SpellItemCompatibility;
import astramusfate.wizardry_tales.spells.SpellErrorHandler;
import electroblob.wizardry.item.SpellActions;
import electroblob.wizardry.spell.Spell;
import electroblob.wizardry.util.ParticleBuilder;
import electroblob.wizardry.util.ParticleBuilder.Type;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.registry.WizardryItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTNT;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockWeb;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.item.EntityMinecartTNT;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * Danger Sense spell - Highlights traps in area including TNT, minecart with TNT, cobweb, tripwires
 * Sorcery, Apprentice tier spell.
 */
public class DangerSense extends Spell {

    public DangerSense() {
        super(WizardryTales.MODID, "danger_sense", SpellActions.SUMMON, false);
        this.addProperties(EFFECT_RADIUS, DURATION);
        this.soundValues(1.0f, 1.2f, 0.4f);
    }

    @Override
    public boolean cast(World world, EntityPlayer caster, EnumHand hand, int ticksInUse, SpellModifiers modifiers) {
        return SpellErrorHandler.safeExecute("DangerSense", () -> {
            if (!SpellErrorHandler.validateSpellCast(world, caster, this, modifiers)) {
                return false;
            }

            if (!SpellErrorHandler.validatePlayer(caster, this)) {
                return false;
            }

            double radius = SpellErrorHandler.safeGetSpellProperty(this, Spell.EFFECT_RADIUS, 15.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, SpellModifiers.POTENCY, 1.0f);
            int duration = (int) (SpellErrorHandler.safeGetSpellProperty(this, Spell.DURATION, 300.0f) *
                    SpellErrorHandler.safeGetSpellModifier(modifiers, "duration", 1.0f));

            radius = Math.max(5.0, Math.min(radius, 30.0));
            duration = Math.max(60, Math.min(duration, 1200));

            BlockPos center = caster.getPosition();
            int trapsFound = 0;
            int maxTraps = 200;
            int particlesLeft = 1500;

            try {
                int blocksScanned = 0;
                int span = (int) (Math.floor(radius) * 2 + 1);
                int SCAN_BLOCK_LIMIT = 60000; // hard cap to avoid overload, still large enough for radius 20
                int maxBlocks = Math.min(span * span * span, SCAN_BLOCK_LIMIT);

                int[] offsets = buildCenterOutOffsets((int) Math.floor(radius));
                outer_x:
                for (int dxIndex = 0; dxIndex < offsets.length && blocksScanned < maxBlocks; dxIndex++) {
                    int dx = offsets[dxIndex];
                    for (int dyIndex = 0; dyIndex < offsets.length && blocksScanned < maxBlocks; dyIndex++) {
                        int dy = offsets[dyIndex];
                        for (int dzIndex = 0; dzIndex < offsets.length && blocksScanned < maxBlocks; dzIndex++) {
                            int dz = offsets[dzIndex];
                            if (trapsFound >= maxTraps) break outer_x;

                            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            if (dist > radius) continue;

                            BlockPos pos = center.add(dx, dy, dz);
                            blocksScanned++;

                            try {
                                if (!world.isBlockLoaded(pos)) continue;

                                Block block = world.getBlockState(pos).getBlock();
                                if (block == null) continue;

                                boolean isDangerous = false;
                                String trapType = "";

                                if (block instanceof BlockTNT || block == Blocks.TNT) {
                                    isDangerous = true;
                                    trapType = "TNT";
                                } else if (block instanceof BlockWeb || block == Blocks.WEB) {
                                    isDangerous = true;
                                    trapType = "Cobweb";
                                } else if (block instanceof BlockTripWire || block == Blocks.TRIPWIRE) {
                                    isDangerous = true;
                                    trapType = "Tripwire";
                                } else if (block == Blocks.TRIPWIRE_HOOK) {
                                    isDangerous = true;
                                    trapType = "Tripwire Hook";
                                }

                                if (isDangerous) {
                                    trapsFound++;

                                    if (world.isRemote) {
                                        try {
                                            BlockPos marker = findVisibleMarkerPos(world, pos);
                                            double baseX = marker.getX() + 0.5;
                                            double baseY = marker.getY() + 0.1;
                                            double baseZ = marker.getZ() + 0.5;

                                            for (int i = 0; i < 50 && particlesLeft > 0; i++) {
                                                double offsetX = (world.rand.nextDouble() - 0.5) * 3.0;
                                                double offsetY = world.rand.nextDouble() * 2.0;
                                                double offsetZ = (world.rand.nextDouble() - 0.5) * 3.0;

                                                double particleX = baseX + offsetX;
                                                double particleY = baseY + offsetY;
                                                double particleZ = baseZ + offsetZ;

                                                if (Double.isFinite(particleX) && Double.isFinite(particleY) && Double.isFinite(particleZ)) {
                                                    ParticleBuilder.create(Type.SPARKLE)
                                                            .pos(particleX, particleY, particleZ)
                                                            .vel(0, 0.05, 0)
                                                            .clr(getTrapColorR(trapType), getTrapColorG(trapType), getTrapColorB(trapType))
                                                            .time(200)
                                                            .spawn(world);
                                                    particlesLeft--;
                                                }
                                            }

                                            for (int ring = 0; ring < 16 && particlesLeft > 0; ring++) {
                                                double angle = (ring * Math.PI * 2) / 16;
                                                double ringX = baseX + Math.cos(angle) * 2.0;
                                                double ringY = baseY + 0.9;
                                                double ringZ = baseZ + Math.sin(angle) * 2.0;

                                                if (Double.isFinite(ringX) && Double.isFinite(ringY) && Double.isFinite(ringZ)) {
                                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                                            .pos(ringX, ringY, ringZ)
                                                            .vel(Math.cos(angle) * 0.02, 0.02, Math.sin(angle) * 0.02)
                                                            .clr(getTrapColorR(trapType), Math.max(0.2f, getTrapColorG(trapType) * 0.8f), 0.0f)
                                                            .time(150)
                                                            .spawn(world);
                                                    particlesLeft--;
                                                }
                                            }

                                            for (int pillar = 0; pillar < 20 && particlesLeft > 0; pillar++) {
                                                double pillarY = baseY + (pillar * 0.2);
                                                double pillarX = baseX + (world.rand.nextDouble() - 0.5) * 0.8;
                                                double pillarZ = baseZ + (world.rand.nextDouble() - 0.5) * 0.8;

                                                if (Double.isFinite(pillarX) && Double.isFinite(pillarY) && Double.isFinite(pillarZ)) {
                                                    ParticleBuilder.create(Type.SPARKLE)
                                                            .pos(pillarX, pillarY, pillarZ)
                                                            .vel(0, 0.03, 0)
                                                            .clr(getTrapColorR(trapType), getTrapColorG(trapType), getTrapColorB(trapType))
                                                            .time(180)
                                                            .spawn(world);
                                                    particlesLeft--;
                                                }
                                            }
                                        } catch (Exception e) {
                                            break;
                                        }
                                    }
                                }

                            } catch (Exception e) {
                                SpellErrorHandler.logWarning("cast", "Failed to process block at " + pos + ": " + e.getMessage(), this);
                            }
                        }
                    }
                }

                try {
                    AxisAlignedBB searchBox = caster.getEntityBoundingBox().grow(radius);
                    List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, searchBox);

                    if (entities != null) {
                        int entitiesScanned = 0;
                        int maxEntities = 100;

                        for (Entity entity : entities) {
                            if (entitiesScanned >= maxEntities || trapsFound >= maxTraps) break;

                            try {
                                if (entity == null || entity.isDead || entity == caster) continue;

                                boolean isDangerous = false;
                                String entityType = "";

                                if (entity instanceof EntityTNTPrimed) {
                                    isDangerous = true;
                                    entityType = "Primed TNT";
                                } else if (entity instanceof EntityMinecartTNT) {
                                    isDangerous = true;
                                    entityType = "TNT Minecart";
                                }

                                if (isDangerous) {
                                    trapsFound++;
                                    entitiesScanned++;

                                    if (world.isRemote) {
                                        try {
                                            for (int ring = 0; ring < 3 && particlesLeft > 0; ring++) {
                                                double ringRadius = (ring + 1) * 1.2;
                                                for (int i = 0; i < 24; i++) {
                                                    double angle = (i * Math.PI * 2) / 24;
                                                    double offsetX = Math.cos(angle) * ringRadius;
                                                    double offsetZ = Math.sin(angle) * ringRadius;
                                                    double offsetY = world.rand.nextDouble() * entity.height;

                                                    double particleX = entity.posX + offsetX;
                                                    double particleY = entity.posY + offsetY;
                                                    double particleZ = entity.posZ + offsetZ;

                                                    if (Double.isFinite(particleX) && Double.isFinite(particleY) && Double.isFinite(particleZ)) {
                                                        float cr = (entity instanceof EntityCreeper) ? 0.2f : 1.0f;
                                                        float cg = (entity instanceof EntityCreeper) ? 1.0f : 0.0f;
                                                        float cb = 0.2f;
                                                        ParticleBuilder.create(Type.SPARKLE)
                                                                .pos(particleX, particleY, particleZ)
                                                                .vel(-offsetX * 0.03, 0.04, -offsetZ * 0.03)
                                                                .clr(cr, cg, cb)
                                                                .time(160)
                                                                .spawn(world);
                                                        particlesLeft--;
                                                    }
                                                }
                                            }

                                            for (int swirl = 0; swirl < 40 && particlesLeft > 0; swirl++) {
                                                double swirlAngle = (swirl * Math.PI * 2) / 10 + world.getTotalWorldTime() * 0.1;
                                                double swirlRadius = 2.5 + Math.sin(world.getTotalWorldTime() * 0.05) * 0.5;
                                                double swirlX = entity.posX + Math.cos(swirlAngle) * swirlRadius;
                                                double swirlY = entity.posY + entity.height * 0.5 + Math.sin(swirlAngle * 2) * 0.5;
                                                double swirlZ = entity.posZ + Math.sin(swirlAngle) * swirlRadius;

                                                if (Double.isFinite(swirlX) && Double.isFinite(swirlY) && Double.isFinite(swirlZ)) {
                                                    float cr2 = (entity instanceof EntityCreeper) ? 0.2f : 1.0f;
                                                    float cg2 = (entity instanceof EntityCreeper) ? 1.0f : 0.2f;
                                                    float cb2 = (entity instanceof EntityCreeper) ? 0.2f : 0.0f;
                                                    ParticleBuilder.create(Type.MAGIC_FIRE)
                                                            .pos(swirlX, swirlY, swirlZ)
                                                            .vel(Math.cos(swirlAngle + Math.PI / 2) * 0.05, 0.02, Math.sin(swirlAngle + Math.PI / 2) * 0.05)
                                                            .clr(cr2, cg2, cb2)
                                                            .time(140)
                                                            .spawn(world);
                                                    particlesLeft--;
                                                }
                                            }

                                            for (int column = 0; column < 15 && particlesLeft > 0; column++) {
                                                double columnY = entity.posY + entity.height + (column * 0.3);
                                                double columnX = entity.posX + (world.rand.nextDouble() - 0.5) * 0.6;
                                                double columnZ = entity.posZ + (world.rand.nextDouble() - 0.5) * 0.6;

                                                if (Double.isFinite(columnX) && Double.isFinite(columnY) && Double.isFinite(columnZ)) {
                                                    float cr3 = (entity instanceof EntityCreeper) ? 0.2f : 1.0f;
                                                    float cg3 = (entity instanceof EntityCreeper) ? 1.0f : 0.0f;
                                                    float cb3 = 0.2f;
                                                    ParticleBuilder.create(Type.SPARKLE)
                                                            .pos(columnX, columnY, columnZ)
                                                            .vel(0, 0.04, 0)
                                                            .clr(cr3, cg3, cb3)
                                                            .time(200)
                                                            .spawn(world);
                                                    particlesLeft--;
                                                }
                                            }
                                        } catch (Exception e) {
                                            break;
                                        }
                                    }
                                }

                            } catch (Exception e) {
                                SpellErrorHandler.logWarning("cast", "Failed to process entity: " + e.getMessage(), this);
                            }
                        }
                    }
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to scan for dangerous entities: " + e.getMessage(), this);
                }

                if (!world.isRemote) {
                    try {
                        caster.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, duration, 0, false, false));
                        caster.addPotionEffect(new PotionEffect(MobEffects.GLOWING, duration / 4, 0, false, false));
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to apply awareness effects: " + e.getMessage(), this);
                    }

                    try {
                        if (trapsFound > 0) {
                            TextComponentString title = new TextComponentString("DANGER SENSE ACTIVATED");
                            title.getStyle().setColor(TextFormatting.RED).setBold(true);
                            caster.sendMessage(title);

                            TextComponentString detected = new TextComponentString(
                                    trapsFound + " dangerous trap(s) detected and highlighted.");
                            detected.getStyle().setColor(TextFormatting.RED);
                            caster.sendMessage(detected);

                            TextComponentString guidance = new TextComponentString(
                                    "Look for the red particle effects marking each threat.");
                            guidance.getStyle().setColor(TextFormatting.GOLD);
                            caster.sendMessage(guidance);
                        } else {
                            TextComponentString clear = new TextComponentString(
                                    "Danger Sense: No immediate threats detected.");
                            clear.getStyle().setColor(TextFormatting.GREEN);
                            caster.sendMessage(clear);

                            TextComponentString safe = new TextComponentString("You may move safely in this area.");
                            safe.getStyle().setColor(TextFormatting.GRAY);
                            caster.sendMessage(safe);
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to send danger message: " + e.getMessage(), this);
                    }
                }

                if (world.isRemote) {
                    try {
                        int particleCount = Math.min(30, (int) (radius * 2));
                        for (int i = 0; i < particleCount; i++) {
                            try {
                                double angle = (i * Math.PI * 2) / particleCount;
                                double distance = radius * (0.7 + world.rand.nextDouble() * 0.3);

                                double x = caster.posX + Math.cos(angle) * distance;
                                double z = caster.posZ + Math.sin(angle) * distance;
                                double y = caster.posY + world.rand.nextDouble() * 3.0;

                                if (Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)) {
                                    ParticleBuilder.create(Type.DARK_MAGIC)
                                            .pos(x, y, z)
                                            .vel((caster.posX - x) * 0.02, 0.01, (caster.posZ - z) * 0.02)
                                            .clr(0.8f, 0.4f, 0.0f)
                                            .time(40)
                                            .spawn(world);
                                }
                            } catch (Exception e) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        SpellErrorHandler.logWarning("cast", "Failed to spawn area effect particles: " + e.getMessage(), this);
                    }
                }

                try {
                    this.playSound(world, caster, ticksInUse, -1, modifiers);
                } catch (Exception e) {
                    SpellErrorHandler.logWarning("cast", "Failed to play spell sound: " + e.getMessage(), this);
                }

                return true;

            } catch (Exception e) {
                SpellErrorHandler.logError("cast", "Error in danger sense execution: " + e.getMessage(), this, e);
                return false;
            }
        });
    }

    @Override
    public boolean applicableForItem(Item item) {
        return SpellItemCompatibility.isItemApplicable(item);
    }

    private BlockPos findVisibleMarkerPos(World world, BlockPos trapPos) {
        try {
            for (int i = 1; i <= 16; i++) {
                BlockPos up = trapPos.up(i);
                if (world.isBlockLoaded(up) && (world.isAirBlock(up) || world.getBlockState(up).getMaterial().isLiquid())) {
                    return up;
                }
            }
        } catch (Exception ignored) {
        }
        return trapPos.up(1);
    }

    private int[] buildCenterOutOffsets(int radius) {
        int[] arr = new int[radius * 2 + 1];
        int idx = 0;
        arr[idx++] = 0;
        for (int i = 1; i <= radius; i++) {
            arr[idx++] = i;
            arr[idx++] = -i;
        }
        return arr;
    }

    private float getTrapColorR(String trapType) {
        if ("Cobweb".equals(trapType)) return 0.3f;
        if ("Tripwire".equals(trapType) || "Tripwire Hook".equals(trapType)) return 1.0f;
        return 1.0f;
    }

    private float getTrapColorG(String trapType) {
        if ("Cobweb".equals(trapType)) return 0.9f;
        if ("Tripwire".equals(trapType) || "Tripwire Hook".equals(trapType)) return 0.8f;
        return 0.1f;
    }

    private float getTrapColorB(String trapType) {
        if ("Cobweb".equals(trapType)) return 1.0f;
        if ("Tripwire".equals(trapType) || "Tripwire Hook".equals(trapType)) return 0.2f;
        return 0.1f;
    }
}
