package astramusfate.wizardry_tales.data.packets;

import astramusfate.wizardry_tales.WizardryTales;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketSyncChantingCodex implements IMessage {
    private String disabledFeatures = "";
    private boolean bypass;
    private boolean chantingEnabled = true;
    private int skillPoints;
    private int skillPointsSpent;
    private long magicalExperience;
    private long magicalExperienceProgress;
    private long magicalExperienceRequired;
    private String skillRanks = "";
    private boolean skillBypass;
    private String skillConfig = "";
    private boolean secondVoiceEnabled;
    private boolean secondVoiceGranted;
    private boolean secondVoiceInfiniteMana;
    private boolean secondVoiceIgnoreStrain;
    private boolean secondVoiceIgnoreSkillRequirements;
    private boolean secondVoiceEnhancedSpellEffects;

    public PacketSyncChantingCodex() {}

    public PacketSyncChantingCodex(String disabledFeatures, boolean bypass, boolean chantingEnabled,
                                   int skillPoints, int skillPointsSpent,
                                   long magicalExperience, long magicalExperienceProgress,
                                   long magicalExperienceRequired,
                                   String skillRanks, boolean skillBypass, String skillConfig,
                                   boolean secondVoiceEnabled, boolean secondVoiceGranted,
                                   boolean secondVoiceInfiniteMana, boolean secondVoiceIgnoreStrain,
                                   boolean secondVoiceIgnoreSkillRequirements,
                                   boolean secondVoiceEnhancedSpellEffects) {
        this.disabledFeatures = disabledFeatures;
        this.bypass = bypass;
        this.chantingEnabled = chantingEnabled;
        this.skillPoints = skillPoints;
        this.skillPointsSpent = skillPointsSpent;
        this.magicalExperience = magicalExperience;
        this.magicalExperienceProgress = magicalExperienceProgress;
        this.magicalExperienceRequired = magicalExperienceRequired;
        this.skillRanks = skillRanks;
        this.skillBypass = skillBypass;
        this.skillConfig = skillConfig;
        this.secondVoiceEnabled = secondVoiceEnabled;
        this.secondVoiceGranted = secondVoiceGranted;
        this.secondVoiceInfiniteMana = secondVoiceInfiniteMana;
        this.secondVoiceIgnoreStrain = secondVoiceIgnoreStrain;
        this.secondVoiceIgnoreSkillRequirements = secondVoiceIgnoreSkillRequirements;
        this.secondVoiceEnhancedSpellEffects = secondVoiceEnhancedSpellEffects;
    }

    public String getDisabledFeatures() { return disabledFeatures; }
    public boolean isBypass() { return bypass; }
    public boolean isChantingEnabled() { return chantingEnabled; }
    public int getSkillPoints() { return skillPoints; }
    public int getSkillPointsSpent() { return skillPointsSpent; }
    public long getMagicalExperience() { return magicalExperience; }
    public long getMagicalExperienceProgress() { return magicalExperienceProgress; }
    public long getMagicalExperienceRequired() { return magicalExperienceRequired; }
    public String getSkillRanks() { return skillRanks; }
    public boolean isSkillBypass() { return skillBypass; }
    public String getSkillConfig() { return skillConfig; }
    public boolean isSecondVoiceEnabled() { return secondVoiceEnabled; }
    public boolean hasSecondVoiceGrant() { return secondVoiceGranted; }
    public boolean hasSecondVoiceInfiniteMana() { return secondVoiceInfiniteMana; }
    public boolean doesSecondVoiceIgnoreStrain() { return secondVoiceIgnoreStrain; }
    public boolean doesSecondVoiceIgnoreSkillRequirements() { return secondVoiceIgnoreSkillRequirements; }
    public boolean hasSecondVoiceEnhancedSpellEffects() { return secondVoiceEnhancedSpellEffects; }

    @Override
    public void toBytes(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, disabledFeatures);
        buffer.writeBoolean(bypass);
        buffer.writeBoolean(chantingEnabled);
        buffer.writeInt(skillPoints);
        buffer.writeInt(skillPointsSpent);
        buffer.writeLong(magicalExperience);
        buffer.writeLong(magicalExperienceProgress);
        buffer.writeLong(magicalExperienceRequired);
        ByteBufUtils.writeUTF8String(buffer, skillRanks);
        buffer.writeBoolean(skillBypass);
        ByteBufUtils.writeUTF8String(buffer, skillConfig);
        buffer.writeBoolean(secondVoiceEnabled);
        buffer.writeBoolean(secondVoiceGranted);
        buffer.writeBoolean(secondVoiceInfiniteMana);
        buffer.writeBoolean(secondVoiceIgnoreStrain);
        buffer.writeBoolean(secondVoiceIgnoreSkillRequirements);
        buffer.writeBoolean(secondVoiceEnhancedSpellEffects);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        disabledFeatures = ByteBufUtils.readUTF8String(buffer);
        bypass = buffer.readBoolean();
        chantingEnabled = buffer.readBoolean();
        skillPoints = buffer.readInt();
        skillPointsSpent = buffer.readInt();
        magicalExperience = buffer.readLong();
        magicalExperienceProgress = buffer.readLong();
        magicalExperienceRequired = buffer.readLong();
        skillRanks = ByteBufUtils.readUTF8String(buffer);
        skillBypass = buffer.readBoolean();
        skillConfig = ByteBufUtils.readUTF8String(buffer);
        secondVoiceEnabled = buffer.readBoolean();
        secondVoiceGranted = buffer.readBoolean();
        secondVoiceInfiniteMana = buffer.readBoolean();
        secondVoiceIgnoreStrain = buffer.readBoolean();
        secondVoiceIgnoreSkillRequirements = buffer.readBoolean();
        secondVoiceEnhancedSpellEffects = buffer.readBoolean();
    }

    public static final class Handler implements IMessageHandler<PacketSyncChantingCodex, IMessage> {
        @Override
        public IMessage onMessage(PacketSyncChantingCodex message, MessageContext context) {
            WizardryTales.proxy.handleChantingCodex(message);
            return null;
        }
    }
}
