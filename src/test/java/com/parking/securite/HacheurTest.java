package com.parking.securite;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HacheurTest {

    @Test
    void testHachageEtVerification() {
        String motDePasse = "monSecret123!";
        String hache = Hacheur.hacher(motDePasse);

        assertNotNull(hache, "Le hash ne doit pas être nul");
        assertNotEquals(motDePasse, hache, "Le hash ne doit pas être égal au mot de passe en clair");
        assertTrue(Hacheur.verifier(motDePasse, hache), "La vérification du mot de passe doit réussir");
        assertFalse(Hacheur.verifier("mauvaisMotDePasse", hache), "La vérification avec un mauvais mot de passe doit échouer");
    }

    @Test
    void testHachageMotDePasseInvalide() {
        assertThrows(IllegalArgumentException.class, () -> Hacheur.hacher(null));
        assertThrows(IllegalArgumentException.class, () -> Hacheur.hacher(""));
    }

    @Test
    void testSelDifferentPourChaqueHachage() {
        // bcrypt génère un sel aléatoire : deux empreintes du même mot de passe sont différentes
        String h1 = Hacheur.hacher("memeMotDePasse");
        String h2 = Hacheur.hacher("memeMotDePasse");
        assertNotEquals(h1, h2);
        assertTrue(h1.startsWith("$2a$12$"), "Facteur de coût 12 attendu");
    }
}
