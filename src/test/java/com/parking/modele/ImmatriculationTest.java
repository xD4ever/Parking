package com.parking.modele;

import com.parking.modele.utilisateur.Immatriculation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ImmatriculationTest {

    @ParameterizedTest
    @CsvSource({
            // SIV, quelle que soit la saisie
            "AB-123-CD, AB-123-CD",
            "ab 123 cd, AB-123-CD",
            "AB123CD, AB-123-CD",
            "' ab.123.cd ', AB-123-CD",
            "WW-001-ZZ, WW-001-ZZ",
            // ancien format FNI
            "123 ABC 75, 123-ABC-75",
            "1234-AB-13, 1234-AB-13",
            "12 abc 2a, 12-ABC-2A",
            "45-XY-971, 45-XY-971",
            "123ABC75, 123-ABC-75"
    })
    void platesValidesNormalisees(String saisie, String attendu) {
        assertEquals(attendu, Immatriculation.normaliser(saisie));
        assertTrue(Immatriculation.estValide(saisie));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "AAAA", "1234", "ZZZZ-9999", "TEST-123", "AB-12-CD", "AB-1234-CD", "ABC-123-DE",
            "AB-000-CD",                 // numéro 000 interdit
            "IO-123-AB", "AB-123-OU",    // I, O et U n'existent pas en SIV
            "SS-123-AB", "AB-123-SS",    // SS interdit
            "123-ABC-20", "123-ABC-96", "123-ABC-00", "123-ABC-977", // départements inexistants
            "0-ABC-75", "12345-AB-75"
    })
    void platesInvalides(String saisie) {
        assertNull(Immatriculation.normaliser(saisie), saisie);
        assertFalse(Immatriculation.estValide(saisie));
    }

    @Test
    void nullRefuse() {
        assertFalse(Immatriculation.estValide(null));
    }
}
