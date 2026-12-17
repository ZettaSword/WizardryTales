package astramusfate.wizardry_tales.events;

import astramusfate.wizardry_tales.api.Solver;
import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.TalesArtemis;
import astramusfate.wizardry_tales.data.EventsBase;
import astramusfate.wizardry_tales.data.Tales;
import com.artemis.artemislib.util.attributes.ArtemisLibAttributes;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeForest;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.UUID;

public class RaceStatsListener extends EventsBase {

    public static final UUID id = UUID.fromString("27739b22-46dd-48af-910f-d858e01e1f48");
    private static final UUID MOON_SPEED_ID = UUID.fromString("31d00475-10e8-4af6-9bb3-0f2de9d37b01");
    private static final UUID MOON_STRENGTH_ID = UUID.fromString("cb94fc06-bd23-4f32-aab0-fb982ce2c021");
    private static final UUID WEREWOLF_ARMOR_HALF_ID = UUID.fromString("27a35fb6-6b72-48cb-927f-e0d03b0e44c3");

    @SubscribeEvent
    public static void racesTicking(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.START && Solver.doEvery(event.player, 20)) {
            EntityPlayer player = event.player;
            tick(player);
        }
    }


    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void racesLogin(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof EntityPlayer) {
            EntityPlayer player = (EntityPlayer) event.getEntity();
            tick(player);
        }
    }

    @SubscribeEvent
    public void racesQuit(PlayerEvent.PlayerLoggedOutEvent event) {
        EntityPlayer player = event.player;
        tick(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void racesClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        tick(event.getEntityPlayer());
    }

    public static void tick(EntityPlayer player) {
        String race = Race.get(player);
        if (!player.world.isRemote && !Tales.races.isRaceEnabled(race)) {
            Race.set(player, Race.human);
            race = Race.get(player);
        }
        double transition = Tales.compat.race_transition;

        String previousRace = player.getEntityData().getString("WizardryTalesLastAppliedRace");
        if (!race.equals(previousRace)) {
            TalesArtemis.nullAttributes(player);
            player.getEntityData().setString("WizardryTalesLastAppliedRace", race);
        }

        IAttributeInstance height = player.getAttributeMap().getAttributeInstance(ArtemisLibAttributes.ENTITY_HEIGHT);
        IAttributeInstance width = player.getAttributeMap().getAttributeInstance(ArtemisLibAttributes.ENTITY_WIDTH);

        IAttributeInstance health = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.MAX_HEALTH);
        IAttributeInstance attack = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.ATTACK_DAMAGE);
        IAttributeInstance attack_speed = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.ATTACK_SPEED);
        IAttributeInstance armor = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.ARMOR);
        IAttributeInstance knockback = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.KNOCKBACK_RESISTANCE);
        IAttributeInstance speed = player.getAttributeMap().getAttributeInstance(SharedMonsterAttributes.MOVEMENT_SPEED);
        boolean wolfForm = Race.werewolf.equals(race)
                && astramusfate.wizardry_tales.api.wizardry.RacialData.getFlag(player, "BeastForm");
        boolean fullMoon = wolfForm && !player.world.isDaytime() && player.world.getMoonPhase() == 0
                && !player.world.isRaining() && player.world.canSeeSky(player.getPosition());
        boolean stackMoonBonuses = Tales.races.werewolfMoonBonusesStack;

        switch (race) {
            case "elf":
                checkMod(player, health, "race health", 10, Solver.ADD);
                checkMod(speed, "race speed", 0.1, Solver.MULTIPLY);
                checkMod(attack, "race attack", -0.3, Solver.MULTIPLY);

                checkMod(height, "race height", 0.1, Solver.MULTIPLY);
                break;
            case "dwarf":
                checkMod(player, health, "race health", -2, Solver.ADD);
                checkMod(speed, "race speed", -0.1, Solver.MULTIPLY);
                checkMod(attack, "race attack", 0.25, Solver.MULTIPLY);

                checkMod(height, "race height", -0.2, Solver.MULTIPLY);
                break;

            case "succubus":
                checkMod(player, health, "race health", -10, Solver.ADD);
                checkMod(speed, "race speed", 0.2, Solver.MULTIPLY);
                checkMod(attack, "race attack", -0.2, Solver.MULTIPLY);
                break;

            case "dryad":
                if (player.world.getBiome(player.getPosition()) instanceof BiomeForest) {
                    checkMod(player, health, "race health", +20, Solver.ADD);
                    checkMod(attack_speed, "race attack speed", 0.2, Solver.MULTIPLY);
                } else {
                    removeMod(player, health, "race health", +20, Solver.ADD);
                    removeMod(attack_speed, "race attack speed", 0.2, Solver.MULTIPLY);
                }
                break;
            case "lich":
                checkMod(player, health, "race health", 10, Solver.ADD);
                checkMod(attack, "race attack", -0.25, Solver.MULTIPLY);
                checkMod(armor, "race armour", -0.1, Solver.MULTIPLY);
                checkMod(knockback, "race knockback", 0.1, Solver.MULTIPLY);

                break;
            case "slime":
                checkMod(health, "race health", -4, Solver.ADD, transition);

                if (player.isSneaking()) {
                    checkMod(height, "race height", -0.5D, Solver.MULTIPLY, transition);
                    checkMod(width, "race width", -0.5D, Solver.MULTIPLY, transition);
                } else if (isAir(player)) {
                    if (transition != 1.0D) {
                        if (player.motionY > 0) {
                            checkMod(height, "race height", -0.5 * Math.min(player.motionY, 1.0D),
                                    Solver.MULTIPLY, transition);
                        }

                        if (player.onGround) {
                            checkMod(height, "race height", 0.0D, Solver.MULTIPLY, transition);
                        } else if (player.motionY < 0.3D) {
                            checkMod(height, "race height",
                                    -0.5 * Math.max(player.motionY, -1.0D), Solver.MULTIPLY, transition);
                        }

                    } else {
                        checkMod(height, "race height", 0.0D, Solver.MULTIPLY);
                    }
                    /*
                    if (player.collidedHorizontally){
                        checkAttributes(height, "race height", 0.0D, Solver.MULTIPLY, 20);
                    }*/
                    checkMod(width, "race width", 0.0D, Solver.MULTIPLY);
                }

                checkMod(knockback, "race knockback", -0.5, Solver.ADD);
                checkMod(attack, "race attack", -0.5, Solver.MULTIPLY);
                checkMod(speed, "race speed", 0.1, Solver.MULTIPLY);
                break;

            case "dragonborn":
                checkMod(player, health, "race health", 4, Solver.ADD);
                checkMod(attack, "race attack", 0.5, Solver.MULTIPLY);
                checkMod(armor, "race armour", Tales.races.dragonbornBaseArmor, Solver.ADD);
                break;
            case "vampire":
                checkMod(player, health, "race health", -2, Solver.ADD);
                checkMod(speed, "race speed", 0.1, Solver.MULTIPLY);
                break;
            case "werewolf":
                if (wolfForm) {
                    checkMod(speed, "race speed", 0.5 + (fullMoon && !stackMoonBonuses ? Tales.races.werewolfMoonSpeedBonus : 0.0D), Solver.MULTIPLY);
                    checkMod(attack_speed, "race attack speed", 0.3, Solver.MULTIPLY);
                    checkMod(attack, "race attack", 0.75 + (fullMoon && !stackMoonBonuses ? Tales.races.werewolfMoonStrengthBonus : 0.0D), Solver.MULTIPLY);
                } else {
                    // Form modifiers share this listener's UUID. Remove by UUID so
                    // full-moon variants are cleared too, even if their amount changed.
                    removeRaceModifier(speed);
                    removeRaceModifier(attack_speed);
                    removeRaceModifier(attack);
                }
                break;
            case "forest_fairy":
                checkMod(player, health, "race health", Tales.races.fairyHealthMultiplier - 1.0D, 2);
                checkMod(height, "race height", -0.70D, Solver.MULTIPLY);
                checkMod(width, "race width", -0.70D, Solver.MULTIPLY);
                checkMod(speed, "race speed", 0.15D, Solver.MULTIPLY);
                break;
            case "shadow":
                checkMod(speed, "race speed", 0.1, Solver.MULTIPLY);
                break;
            case "infernal":
                checkMod(player, health, "race health", 2, Solver.ADD);
                break;
            case "tideborn":
                checkMod(speed, "race speed", player.isInWater() ? 0.35D : 0.0D, Solver.MULTIPLY);
                break;
            case "stoneborn":
                checkMod(player, health, "race health", 8, Solver.ADD);
                checkMod(speed, "race speed", Tales.races.stonebornMovementMultiplier - 1.0D, Solver.MULTIPLY);
                checkMod(armor, "race armour", 0.25D, Solver.MULTIPLY);
                checkMod(knockback, "race knockback", 1.0D, Solver.ADD);
                break;
            case "aetherborn":
                checkMod(player, health, "race health", Tales.races.aetherbornHealthMultiplier - 1.0D, 2);
                checkMod(attack, "race attack", -0.15D, Solver.MULTIPLY);
                break;
            case "sylvan":
                checkMod(player, health, "race health", 2, Solver.ADD);
                checkMod(speed, "race speed", 0.05D, Solver.MULTIPLY);
                break;
            case "voidborn":
                checkMod(speed, "race speed", 0.1D, Solver.MULTIPLY);
                break;
            case "crystallian":
                checkMod(armor, "race armour", 0.2D, Solver.MULTIPLY);
                checkMod(speed, "race speed", -0.1D, Solver.MULTIPLY);
                break;
            case "zephyr":
                checkMod(player, health, "race health", Tales.races.zephyrHealthMultiplier - 1.0D, 2);
                checkMod(speed, "race speed", wearingHeavyArmor(player) ? 0.05D : 0.2D, Solver.MULTIPLY);
                break;
            case "changeling":
                checkMod(speed, "race speed", 0.05D, Solver.MULTIPLY);
                break;
            case "frostborn":
                checkMod(player, health, "race health", 2, Solver.ADD);
                break;

            default:
                TalesArtemis.nullAttributes(player);
                break;
        }

        setUnique(speed, MOON_SPEED_ID, "Werewolf full moon speed",
                fullMoon && stackMoonBonuses ? Tales.races.werewolfMoonSpeedBonus : 0.0D);
        setUnique(attack, MOON_STRENGTH_ID, "Werewolf full moon strength",
                fullMoon && stackMoonBonuses ? Tales.races.werewolfMoonStrengthBonus : 0.0D);
        double armorReduction = 0.0D;
        if (wolfForm) {
            // Armor inventory order is feet, legs, chest, head; only the first two slots remain in wolf form.
            for (int slot : new int[]{0, 1}) {
                ItemStack stack = player.inventory.armorInventory.get(slot);
                if (!stack.isEmpty() && stack.getItem() instanceof net.minecraft.item.ItemArmor) {
                    armorReduction += ((net.minecraft.item.ItemArmor) stack.getItem()).damageReduceAmount;
                }
            }
        }
        setUnique(armor, WEREWOLF_ARMOR_HALF_ID, "Werewolf reduced worn armour", -armorReduction * 0.5D, 0);
    }

    private static void setUnique(IAttributeInstance attribute, UUID uuid, String name, double amount) {
        setUnique(attribute, uuid, name, amount, Solver.MULTIPLY);
    }

    private static void setUnique(IAttributeInstance attribute, UUID uuid, String name, double amount, int operation) {
        if (attribute == null) return;
        AttributeModifier previous = attribute.getModifier(uuid);
        if (previous != null && Math.abs(previous.getAmount() - amount) < 0.000001D) return;
        if (previous != null) attribute.removeModifier(previous);
        if (amount != 0.0D) attribute.applyModifier(new AttributeModifier(uuid, name, amount, operation).setSaved(true));
    }

    private static void removeRaceModifier(IAttributeInstance attribute) {
        if (attribute == null) return;
        AttributeModifier modifier = attribute.getModifier(id);
        if (modifier != null) attribute.removeModifier(modifier);
    }

    private static boolean wearingHeavyArmor(EntityPlayer player) {
        for (ItemStack stack : player.inventory.armorInventory) {
            if (!stack.isEmpty() && stack.getItem() instanceof net.minecraft.item.ItemArmor
                    && ((net.minecraft.item.ItemArmor) stack.getItem()).damageReduceAmount >= 6) return true;
        }
        return false;
    }

    public static boolean isAir(EntityPlayer player) {
        return player.world.getBlockState(player.getPosition().up(1)).getBlock() == Blocks.AIR;
    }

    public static AttributeModifier newMod(String name, double amount, int operation) {
        return new AttributeModifier(id, name, amount, operation);
    }

    /**
     * Specifically to force update on client. Eh.
     **/
    public static void checkMod(EntityPlayer player, IAttributeInstance check, String name, double value, int operation) {
        if (player == null || check == null) return;
        AttributeModifier mod = newMod(name, value, operation);
        if (!check.hasModifier(mod)) {
            check.applyModifier(mod);
            if (check.getAttribute() == SharedMonsterAttributes.MAX_HEALTH) {
                player.setHealth(player.getHealth() - 1);
                player.setHealth(player.getHealth());
            }
        } else {
            AttributeModifier par = check.getModifier(id);
            if (par != null) {
                if (par.getAmount() != value) {
                    check.removeModifier(id);
                    check.applyModifier(mod);
                    if (check.getAttribute() == SharedMonsterAttributes.MAX_HEALTH) {
                        player.setHealth(player.getHealth() - 1);
                        player.setHealth(player.getHealth());
                    }
                }
            }
        }
    }

    /**
     * Specifically to force update on client. Eh.
     **/
    public static void removeMod(EntityPlayer player, IAttributeInstance check, String name, double value, int operation) {
        if (player == null || check == null) return;
        AttributeModifier mod = newMod(name, value, operation);
        if (check.hasModifier(mod)) {
            check.removeModifier(id);
            player.setHealth(player.getHealth() - 1);
            player.setHealth(player.getHealth());
        }
    }


    public static void checkMod(IAttributeInstance check, String name, double value, int operation) {
        if (check == null) return;
        AttributeModifier mod = newMod(name, value, operation);
        if (!check.hasModifier(mod)) {
            check.applyModifier(mod);
        } else {
            AttributeModifier par = check.getModifier(id);
            if (par != null) {
                if (par.getAmount() != value) {
                    check.removeModifier(id);
                    check.applyModifier(mod);
                }
            }
        }
    }

    public static void removeMod(IAttributeInstance check, String name, double value, int operation) {
        if (check == null) return;
        AttributeModifier mod = newMod(name, value, operation);
        if (check.hasModifier(mod)) {
            check.removeModifier(id);
        }
    }

    public static void checkMod(IAttributeInstance check, String name, double value, int operation, double speed) {
        if (check == null) return;
        AttributeModifier mod = newMod(name, value, operation);
        double difference;
        if (!check.hasModifier(mod)) {
            check.applyModifier(mod);
        } else {
            AttributeModifier par = check.getModifier(id);
            if (par != null) {
                if (par.getAmount() > value) {
                    difference = par.getAmount() - value;
                    mod = newMod(name, par.getAmount() - difference / speed, operation).setSaved(true);
                    check.removeModifier(id);
                    check.applyModifier(mod);
                } else if (par.getAmount() < value) {
                    difference = value - par.getAmount();
                    mod = newMod(name, par.getAmount() + difference / speed, operation).setSaved(true);
                    check.removeModifier(id);
                    check.applyModifier(mod);
                }
            }
        }
    }
}
