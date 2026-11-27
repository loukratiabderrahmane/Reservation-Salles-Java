package ds;

import java.io.Serializable;

public record Request(Action action, String... arguments) implements Serializable {
    public enum Action {
        LOGIN, SALLES, RESERVATIONS, AJOUTER, MODIFIER, ANNULER, SUPPRIMER,
        AJOUTER_SALLE, MODIFIER_SALLE, SUPPRIMER_SALLE
    }
}
