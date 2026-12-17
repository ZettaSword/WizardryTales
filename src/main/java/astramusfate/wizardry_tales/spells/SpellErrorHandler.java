package astramusfate.wizardry_tales.spells;

import astramusfate.wizardry_tales.WizardryTales;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import electroblob.wizardry.util.SpellModifiers;
import electroblob.wizardry.spell.Spell;

/**
 * Centralized error handling and validation for all spells
 * Ensures spells never fail catastrophically
 */
public class SpellErrorHandler {

    /**
     * Validates basic spell casting prerequisites
     */
    public static boolean validateSpellCast(World world, EntityLivingBase caster, Spell spell, SpellModifiers modifiers) {
        try {
            if (world == null) {
                logError("validateSpellCast", "World is null", spell);
                return false;
            }

            if (caster == null) {
                logError("validateSpellCast", "Caster is null", spell);
                return false;
            }

            if (spell == null) {
                logError("validateSpellCast", "Spell is null", null);
                return false;
            }

            if (modifiers == null) {
                logError("validateSpellCast", "SpellModifiers is null", spell);
                return false;
            }

            if (caster.isDead) {
                logWarning("validateSpellCast", "Caster is dead", spell);
                return false;
            }

            if (!world.isRemote && !world.isBlockLoaded(caster.getPosition())) {
                logWarning("validateSpellCast", "Caster position not loaded", spell);
                return false;
            }

            return true;

        } catch (Exception e) {
            logError("validateSpellCast", "Exception during validation: " + e.getMessage(), spell, e);
            return false;
        }
    }

    /**
     * Safe wrapper for executing spell logic
     */
    public static boolean safeExecute(String spellName, SpellLogic spellLogic) {
        try {
            return spellLogic.execute();
        } catch (Exception e) {
            logError("safeExecute", "Exception in spell " + spellName + ": " + e.getMessage(), null, e);
            return false;
        }
    }

    /**
     * Validates entity target for spells
     */
    public static boolean validateTarget(EntityLivingBase target, Spell spell) {
        try {
            if (target == null) {
                logWarning("validateTarget", "Target is null", spell);
                return false;
            }

            if (target.isDead) {
                logWarning("validateTarget", "Target is dead", spell);
                return false;
            }

            if (target.world == null) {
                logWarning("validateTarget", "Target world is null", spell);
                return false;
            }

            return true;

        } catch (Exception e) {
            logError("validateTarget", "Exception during target validation: " + e.getMessage(), spell, e);
            return false;
        }
    }

    /**
     * Validates player-specific requirements
     */
    public static boolean validatePlayer(EntityPlayer player, Spell spell) {
        try {
            if (!validateTarget(player, spell)) {
                return false;
            }

            if (player.capabilities == null) {
                logWarning("validatePlayer", "Player capabilities is null", spell);
                return false;
            }

            return true;

        } catch (Exception e) {
            logError("validatePlayer", "Exception during player validation: " + e.getMessage(), spell, e);
            return false;
        }
    }

    /**
     * Safe method to get spell property with fallback
     */
    public static float safeGetSpellProperty(Spell spell, String property, float fallback) {
        try {
            if (spell == null || property == null) {
                return fallback;
            }

            Number value = spell.getProperty(property);
            if (value == null || !Float.isFinite(value.floatValue())) {
                logWarning("safeGetSpellProperty", "Invalid property value for " + property, spell);
                return fallback;
            }

            return value.floatValue();

        } catch (Exception e) {
            logError("safeGetSpellProperty", "Exception getting property: " + e.getMessage(), spell, e);
            return fallback;
        }
    }

    /**
     * Safe method to get modifier value with fallback
     */
    public static float safeGetSpellModifier(SpellModifiers modifiers, String modifier, float fallback) {
        try {
            if (modifiers == null || modifier == null) {
                return fallback;
            }

            float value = modifiers.get(modifier);
            if (Float.isNaN(value) || Float.isInfinite(value)) {
                return fallback;
            }

            return value;

        } catch (Exception e) {
            logError("safeGetSpellModifier", "Exception getting modifier: " + e.getMessage(), null, e);
            return fallback;
        }
    }

    /**
     * Logs error messages
     */
    public static void logError(String method, String message, Spell spell, Exception e) {
        String spellName = "Unknown";
        try {
            if (spell != null && spell.getRegistryName() != null) {
                spellName = spell.getRegistryName().toString();
            }
        } catch (Exception ex) {
        }
        WizardryTales.log.error("[SpellErrorHandler." + method + "] " + message + " (Spell: " + spellName + ")", e);
    }

    public static void logError(String method, String message, Spell spell) {
        String spellName = "Unknown";
        try {
            if (spell != null && spell.getRegistryName() != null) {
                spellName = spell.getRegistryName().toString();
            }
        } catch (Exception ex) {
        }
        WizardryTales.log.error("[SpellErrorHandler." + method + "] " + message + " (Spell: " + spellName + ")");
    }

    /**
     * Logs warning messages
     */
    public static void logWarning(String method, String message, Spell spell) {
        String spellName = "Unknown";
        try {
            if (spell != null && spell.getRegistryName() != null) {
                spellName = spell.getRegistryName().toString();
            }
        } catch (Exception ex) {
        }
        WizardryTales.log.warn("[SpellErrorHandler." + method + "] " + message + " (Spell: " + spellName + ")");
    }

    /**
     * Functional interface for spell logic execution
     */
    @FunctionalInterface
    public interface SpellLogic {
        boolean execute() throws Exception;
    }
}
