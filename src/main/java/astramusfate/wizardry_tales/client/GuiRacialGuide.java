package astramusfate.wizardry_tales.client;

import astramusfate.wizardry_tales.api.wizardry.Race;
import astramusfate.wizardry_tales.api.wizardry.RacialData;
import astramusfate.wizardry_tales.data.Tales;
import astramusfate.wizardry_tales.proxy.ClientProxy;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Scrollable, read-only guide to race abilities and their magic-system interaction. */
public final class GuiRacialGuide extends GuiScreen {
    private String selectedRace = Race.human;
    private int raceScroll;
    private int detailsScroll;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int listWidth;

    public GuiRacialGuide() {
        if (net.minecraft.client.Minecraft.getMinecraft().player != null) {
            selectedRace = Race.get(net.minecraft.client.Minecraft.getMinecraft().player);
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        left = 12;
        top = 12;
        panelWidth = Math.max(220, width - 24);
        panelHeight = Math.max(180, height - 48);
        listWidth = Math.max(120, Math.min(205, panelWidth / 4));
        buttonList.clear();
        buttonList.add(new GuiButton(0, width - 94, height - 28, 82, 20, I18n.format("gui.done")));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int right = left + panelWidth;
        int bottom = top + panelHeight;
        drawRect(left, top, right, bottom, 0xF0202326);
        drawRect(left, top, right, top + 3, 0xFFF1A400);
        drawString(fontRenderer, "RACIAL GUIDE", left + 12, top + 11, 0xFFF1A400);
        String current = Race.info(Race.get(mc.player)).displayName;
        drawString(fontRenderer, "Current race: " + current, left + 12, top + 27, 0xFFB7BCC2);

        int listTop = top + 50;
        int listBottom = bottom - 10;
        int detailLeft = left + listWidth + 12;
        drawRect(left + 8, listTop - 4, left + listWidth + 4, listBottom, 0xFF292D31);
        drawRect(detailLeft - 4, listTop - 4, right - 8, listBottom, 0xFF292D31);
        drawString(fontRenderer, "RACES", left + 14, listTop + 2, 0xFF9EA4AA);
        int rowY = listTop + 19;
        int visibleRows = Math.max(1, (listBottom - rowY - 4) / 22);
        List<String> ids = Race.ids();
        raceScroll = clamp(raceScroll, 0, Math.max(0, ids.size() - visibleRows));
        for (int i = 0; i < visibleRows && i + raceScroll < ids.size(); i++) {
            String id = ids.get(i + raceScroll);
            int y = rowY + i * 22;
            if (id.equals(selectedRace)) drawRect(left + 9, y - 2, left + listWidth + 3, y + 17, 0xFF493514);
            if (id.equals(Race.get(mc.player))) drawRect(left + 14, y + 5, left + 18, y + 9, 0xFFF1A400);
            Race.RaceInfo info = Race.info(id);
            drawString(fontRenderer, info == null ? id : info.displayName,
                    left + 25, y, id.equals(selectedRace) ? 0xFFFFD46A : 0xFFE1E4E7);
        }

        List<String> lines = details(selectedRace);
        int lineY = listTop + 3;
        int visibleLines = Math.max(1, (listBottom - lineY - 7) / 11);
        detailsScroll = clamp(detailsScroll, 0, Math.max(0, lines.size() - visibleLines));
        int x = detailLeft + 5;
        for (int i = detailsScroll; i < lines.size() && i < detailsScroll + visibleLines; i++) {
            String raw = lines.get(i);
            int color = raw.startsWith("#") ? 0xFFF1A400 : 0xFFE5E7E9;
            String text = raw.startsWith("#") ? raw.substring(1) : raw;
            for (String wrapped : fontRenderer.listFormattedStringToWidth(text, right - x - 20)) {
                if (lineY + 9 > listBottom) break;
                drawString(fontRenderer, wrapped, x, lineY, color);
                lineY += 11;
            }
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private List<String> details(String race) {
        Race.RaceInfo info = Race.info(race);
        List<String> out = new ArrayList<>();
        out.add("#" + (info == null ? race : info.displayName));
        out.add("#IDENTITY");
        out.add(info == null ? "A legacy race retained for existing worlds." : info.description);
        out.add("#STATUS");
        if (!Tales.races.isRaceEnabled(race)) out.add("Disabled by server configuration. Existing players are returned to Human form.");
        else out.add(race.equals(Race.get(mc.player)) ? "This is your current race." : "Browse this entry without changing your race.");
        out.add("#ABILITIES AND TRAITS");
        addRaceDetails(out, race);
        out.add("#MAGIC INTERACTION");
        addMagicDetails(out, race);
        out.add("#ACQUISITION");
        out.add(acquisition(race));
        out.add("#ABILITY KEY");
        if (Race.dragonborn.equals(race)) {
            out.add("P toggles breath; Sneak + P or Sneak + right-click extends/folds wings. Open wings enable flight. Jump to rise; Sneak to descend.");
        } else if (Race.elf.equals(race)) {
            out.add("No P ability. Sneak while jumping for an extra lift; fully draw a bow to use the stronger-shot bonus.");
        } else if (Race.dwarf.equals(race)) {
            out.add("No P ability. Right-click with a pickaxe to reveal nearby ores; this also grants Haste underground.");
        } else if (Race.dryad.equals(race)) {
            out.add("No P ability. Empty-hand right-click changes nearby surface biomes into Forest; 5-second cooldown.");
        } else if (Race.succubus.equals(race)) {
            out.add("Empty-hand right-click charms an eligible creature within 16 blocks. Eligible creatures may also be charmed passively within 8 blocks; player targets are disabled by default.");
        } else {
            out.add("P - shared racial ability key; the active race selects its action.");
        }
        out.add("#PROGRESSION");
        out.add("Race does not change your Wand Casting or Chanting skill points, Codex knowledge, saved chants, or voice shortcuts.");
        return out;
    }

    private void addRaceDetails(List<String> out, String race) {
        switch (race) {
            case Race.dragonborn: add(out, "Strong melee; powerful fire and elemental resistance; open bat-like wings for flight; mana-fed flame breath that burns and damages targets along your view direction.", "Cannot wear armor, wield swords, axes or shields; meat-only diet; sinks in water."); break;
            case Race.vampire: add(out, "A successful melee hit awakens Vampire state; use the racial ability key to toggle it. While active, spell potency doubles and night vision is granted. Each successful spell costs 1 health point (half a heart), once per cast. Melee attacks steal life; eligible summons or consenting players can become temporary familiars.", "Direct sunlight burns without head protection."); break;
            case Race.succubus: add(out, "Empty-hand right-click charms an eligible creature at range; eligible creatures can also be charmed passively. Melee hits seduce and weaken targets while healing and strengthening you. Succubi are immune to fire and lava.", "Lower maximum health, 20% less melee damage and 10% more damage from non-fire sources. Necromancy is amplified; other elements are less effective."); break;
            case Race.werewolf: add(out, "Toggle a fast, strong wolf form; night vision and short-range creature sensing; full-moon regeneration and bonuses.", "Wolf form cannot cast; only meat is digestible; human-form magic has reduced potency."); break;
            case Race.angel: add(out, "Artifact-linked flight; ordinary damage resistance; undead can be attacked.", "Ordinary living targets cannot be harmed; hostile mobs still target you; non-radiant magic remains dangerous."); break;
            case Race.lich: add(out, "Undead; poison and decay immunity; no food requirement; limited fatal-hit protection paid with experience.", "Cannot sleep; sun burns without head protection; physical damage hurts more; healing potions harm."); break;
            case Race.forest_fairy: add(out, "Small body, flight, wind gust, nature affinity, and partial Earth/Lightning magic resistance.", "Reduced maximum health."); break;
            case Race.shadow: add(out, "Use the racial ability key, or sneak and right-click with empty hands, to phase through blocks and creatures. No wand is needed. You become invisible automatically in low light.", "Phasing costs mana and has a cooldown; increased incoming damage; reduced physical damage; bows are disabled."); break;
            case Race.slime: add(out, "Elastic, reduced knockback, and a strong landing bounce.", "Small stature and reduced physical strength."); break;
            case Race.infernal: add(out, "Fire and lava cannot hurt you, and lava restores health over time. Press P to enter Living Flame: a visible fiery form whose aura ignites and damages nearby creatures. It drains mana while active and stops if toggled off, your mana runs out, or you get wet.", "Water and frost are dangerous; fire spells generate less strain."); break;
            case Race.tideborn: add(out, "Water breathing, underwater vision and speed; can shape currents.", "Hot, dry environments and the Nether weaken you."); break;
            case Race.stoneborn: add(out, "High health and armor, knockback resistance, no food need, and mineral-based healing.", "Slow and heavy; sinks in water; magic generates more strain."); break;
            case Race.aetherborn: add(out, "Expanded mana, strain recovery, and nearby magical-object awareness.", "Lower health and melee strength; suppression strongly disrupts racial magic."); break;
            case Race.sylvan: add(out, "Sunlight recovery, nearby crop growth, nature-magic efficiency, and a defensive root stance.", "Fire and the Nether hinder you; recovery is weaker without sun or water."); break;
            case Race.voidborn: add(out, "Void Step, fall immunity, and more efficient spatial magic; Endermen remain neutral.", "Lower natural recovery; spatial anchors can block Void Step."); break;
            case Race.crystallian: add(out, "Resists magical projectiles, reflects part of incoming magic, and stores/transfers mana. Sneak and use the ability key to store mana.", "Physical impacts are more dangerous; mana regenerates more slowly."); break;
            case Race.zephyr: add(out, "Fast movement, slow falling, and an air dash.", "Lower health; heavy armor disables the dash."); break;
            case Race.changeling: add(out, "Look at a supported creature and press the racial ability key to copy it; press the key again to return to normal.", "Player appearance copying is off by default. Servers can enable it; players opt in with /racialconsent disguise on. No copied abilities or permissions."); break;
            case Race.frostborn: add(out, "Ice immunity and amplification, snow-biome recovery, and a temporary slowing frost aura.", "Fire and hot environments are dangerous."); break;
            case Race.elf:
                add(out,
                        "Legacy race with pointed ears. +10 maximum health points, +10% movement speed, -30% attack damage, and +10% height.",
                        "In Forest biomes: Speed and rapid food restoration. In non-Forest biomes at temperature 2.0 or higher: Weakness.",
                        "Sneaking while jumping adds lift. Fully drawing a bow (at least 45 charge) upgrades the shot to full charge.",
                        "Deals 40% more magical damage. These legacy traits remain active for existing Elf characters.");
                break;
            case Race.dwarf:
                add(out,
                        "Legacy race with a beard. -2 maximum health points, -10% movement speed, +25% attack damage, and 20% shorter height.",
                        "Takes 20% less non-magical damage and breaks blocks 25% faster. Anvils never break while you use them.",
                        "In dim underground areas, gains Night Vision. Right-click with a pickaxe to highlight nearby ores and stone; underground use also grants brief Haste.",
                        "The ore-finding pickaxe ability has a 3-second cooldown and uses pickaxe durability when ores are found.");
                break;
            case Race.dryad:
                add(out,
                        "Legacy nature race with vine visuals. In Forest biomes: +20 maximum health points, +20% attack speed, and rapid food restoration.",
                        "Outside Forest biomes, loses its Forest bonuses and receives Blindness.",
                        "Empty-hand right-click changes nearby surface biomes into Forest, within about 10 blocks; 5-second cooldown. Requires permission to modify the area.");
                break;
            default: add(out, "No supernatural restrictions. Humans may fully master either magic discipline.");
        }
    }

    private void addMagicDetails(List<String> out, String race) {
        if (race.equals(Race.dragonborn)) add(out, "Strain x1.20; spell potency x2.");
        else if (race.equals(Race.vampire)) add(out, "Night strain x0.85; empowered magic potency x2.");
        else if (race.equals(Race.succubus)) add(out, "Necromancy potency x" + Tales.races.succubusNecromancyPotencyMultiplier
                + "; other element potency x" + Tales.races.succubusOtherElementPotencyMultiplier + ".");
        else if (race.equals(Race.werewolf)) add(out, "Human form: strain x1.50. Beast form blocks casting.");
        else if (race.equals(Race.angel)) add(out, "Strain x0.80.");
        else if (race.equals(Race.lich)) add(out, "Strain x0.65.");
        else if (race.equals(Race.forest_fairy)) add(out, "Nature-magic strain x0.70.");
        else if (race.equals(Race.shadow)) add(out, "Strain x0.90; potency x1.30.");
        else if (race.equals(Race.infernal)) add(out, "Fire-magic strain x0.60; fire spells are amplified.");
        else if (race.equals(Race.tideborn)) add(out, "Underwater strain x0.65.");
        else if (race.equals(Race.stoneborn)) add(out, "Strain x1.25.");
        else if (race.equals(Race.aetherborn)) add(out, "Strain x0.65.");
        else if (race.equals(Race.sylvan)) add(out, "Nature-magic strain x0.60.");
        else if (race.equals(Race.voidborn)) add(out, "Spatial-magic strain x0.70.");
        else if (race.equals(Race.crystallian)) add(out, "Strain x0.85.");
        else if (race.equals(Race.zephyr)) add(out, "Movement-magic strain x0.65.");
        else if (race.equals(Race.changeling)) add(out, "Transformation-magic strain x0.60.");
        else if (race.equals(Race.frostborn)) add(out, "Ice-magic strain x0.60; ice spells are amplified.");
        else if (race.equals(Race.elf)) add(out, "Chanting Lightning potency x1.40. Wand spells gain x1.25 blast/range; Lightning wand potency x1.54 and Earth x1.10. Lightning/Earth wand spells cost and cool down at x0.50; other wand elements cost x3. Strain is unchanged.");
        else if (race.equals(Race.dwarf)) add(out, "Wand Fire/Earth potency x2. Other wand elements cost x3 and have x1.50 cooldown. Strain is unchanged.");
        else if (race.equals(Race.dryad)) add(out, "Chanting Earth potency x1.50. Wand Earth potency x7.50; other wand elements cost x10 and have x1.50 cooldown. Strain is unchanged.");
        else add(out, "Ordinary Magical Strain values; skill-tree progression works normally.");
        add(out, "These modifiers never grant Codex knowledge, skill nodes, infinite mana, or strain immunity.");
    }

    private String acquisition(String race) {
        if (race.equals(Race.human)) return "Default race; use the Humanity ritual to return to Human.";
        if (race.equals(Race.succubus)) return "Craft the Ritual of Lust and activate it in the Nether while Human. The ritual's consumed offering is configurable in server settings.";
        if (race.equals(Race.angel)) return "Equip the Angel artifact; removing it restores the previous race.";
        if (race.equals(Race.elf) || race.equals(Race.dwarf) || race.equals(Race.dryad)) return "Legacy race data is preserved for existing worlds.";
        List<String> ingredients = new ArrayList<>();
        String[] ids = Tales.races.ritualIngredientsFor(race);
        if (ids != null) {
            for (String id : ids) {
                if (id == null || id.trim().isEmpty()) continue;
                try {
                    net.minecraft.item.Item item = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS
                            .getValue(new net.minecraft.util.ResourceLocation(id.trim()));
                    if (item != null) ingredients.add(new net.minecraft.item.ItemStack(item).getDisplayName());
                } catch (RuntimeException ignored) { }
            }
        }
        String displayName = Race.info(race) == null ? race : Race.info(race).displayName;
        String base = "Use the " + displayName + " ritual.";
        return ingredients.isEmpty() ? base + " See the ritual item for its configured ingredient list."
                : base + " Required items: " + String.join(", ", ingredients) + ".";
    }

    private static void add(List<String> out, String... values) { for (String value : values) out.add(value); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) mc.displayGuiScreen(null);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        int listTop = top + 69;
        int listBottom = top + panelHeight - 10;
        if (mouseX >= left + 8 && mouseX <= left + listWidth + 4 && mouseY >= listTop && mouseY < listBottom) {
            int row = (mouseY - listTop) / 22;
            int index = raceScroll + row;
            if (index >= 0 && index < Race.ids().size()) {
                selectedRace = Race.ids().get(index);
                detailsScroll = 0;
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int amount = Mouse.getEventDWheel();
        if (amount == 0) return;
        int mouseX = Mouse.getEventX() * width / mc.displayWidth;
        int mouseY = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (mouseX < left + listWidth + 8) raceScroll = Math.max(0, raceScroll + (amount < 0 ? 1 : -1));
        else detailsScroll = Math.max(0, detailsScroll + (amount < 0 ? 2 : -2));
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}
