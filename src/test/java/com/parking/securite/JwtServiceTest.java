package com.parking.securite;

import com.parking.modele.utilisateur.Utilisateur;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    @Test
    void jetonValideRenvoieIdUtilisateur() {
        JwtService jwt = new JwtService(JwtService.secretAleatoire(), 1);
        Utilisateur u = new Utilisateur(42, "Zouch", "Malek", "m@x.fr", "h", null, null, "CONDUCTEUR");
        assertEquals(42, jwt.verifier(jwt.creerJeton(u)));
    }

    @Test
    void jetonFalsifieOuAutreSecretEstRefuse() {
        JwtService jwt = new JwtService(JwtService.secretAleatoire(), 1);
        JwtService autre = new JwtService(JwtService.secretAleatoire(), 1);
        Utilisateur u = new Utilisateur(1, "a", "b", "c@d.fr", "h", null, null, "ADMIN");
        assertNull(autre.verifier(jwt.creerJeton(u)));
        assertNull(jwt.verifier("n'importe.quoi.ici"));
    }

    @Test
    void secretTropCourtRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("court", 1));
    }
}
