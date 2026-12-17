package astramusfate.wizardry_tales.events;

import electroblob.wizardry.data.IStoredVariable;
import electroblob.wizardry.data.Persistence;

public class RacesWizardData {
    public static final IStoredVariable<Integer> succubus_timer = IStoredVariable.StoredVariable.ofInt("succubus_timer", Persistence.DIMENSION_CHANGE).setSynced();

}
