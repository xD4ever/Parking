package com.parking.securite;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RegleMotDePasseTest {

    @ParameterizedTest
    @ValueSource(strings = {"Un-Mot-De-Passe-Solide", "Exactement16car!", "Garéo#Valenciennes2026", "ÉtéÀLaPlage!!!!!"})
    void accepte(String mdp) {
        assertTrue(RegleMotDePasse.estValide(mdp), mdp);
        assertNull(RegleMotDePasse.probleme(mdp));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Court-1!|Au moins 16 caractères",
            "Quinzecaracter!|Au moins 16 caractères",
            "tout-en-minuscules-1!|Au moins une lettre majuscule",
            "TOUT-EN-MAJUSCULES-1!|Au moins une lettre minuscule",
            "SansCaractereSpecial1|Au moins un caractère spécial (! ? @ # - _ ...)",
            "Avec des espaces seulement|Au moins un caractère spécial (! ? @ # - _ ...)"
    })
    void refuseAvecLeBonMessage(String mdp, String message) {
        assertFalse(RegleMotDePasse.estValide(mdp), mdp);
        assertEquals(message, RegleMotDePasse.probleme(mdp));
    }

    @Test
    void nullRefuse() {
        assertFalse(RegleMotDePasse.estValide(null));
    }
}
