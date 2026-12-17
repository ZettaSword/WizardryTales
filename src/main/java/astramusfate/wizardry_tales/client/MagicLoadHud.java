package astramusfate.wizardry_tales.client;

/** Client-side cache for server-synchronized Magical Strain HUD data. */
public final class MagicLoadHud {
    private static float strain;
    private static float strainMaximum = 100.0F;
    private static int stage;

    public static void update(float currentStrain, float maxStrain, int strainStage) {
        strain = currentStrain;
        strainMaximum = Math.max(1.0F, maxStrain);
        stage = Math.max(0, strainStage);
    }

    public static float getClientStrain() { return strain; }
    public static float getClientMaximumStrain() { return strainMaximum; }
    public static int getClientStage() { return stage; }

    public static String getClientStageName() {
        switch (stage) {
            case 1: return "Mild fatigue";
            case 2: return "Magical fatigue";
            case 3: return "Severe fatigue";
            case 4: return "Critical exhaustion";
            case 5: return "Exhausted";
            default: return "Stable";
        }
    }

}
