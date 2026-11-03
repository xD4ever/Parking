package com.parking.securite;

public class HacheurTest {

    public static void main(String[] args) {
        testHachageEtVerification();
        testHachageMotDePasseInvalide();
        System.out.println("Tous les tests de HacheurTest ont réussi !");
    }

    public static void testHachageEtVerification() {
        String motDePasse = "monSecret123!";
        String hache = Hacheur.hacher(motDePasse);

        assert hache != null : "Le hash ne doit pas être nul";
        assert !hache.equals(motDePasse) : "Le hash ne doit pas être égal au mot de passe en clair";
        assert Hacheur.verifier(motDePasse, hache) : "La vérification du mot de passe doit réussir";
        assert !Hacheur.verifier("mauvaisMotDePasse", hache) : "La vérification avec un mauvais mot de passe doit échouer";
    }

    public static void testHachageMotDePasseInvalide() {
        try {
            Hacheur.hacher(null);
            assert false : "Hacher null aurait dû lever une exception";
        } catch (IllegalArgumentException e) {
            // Attendu
        }

        try {
            Hacheur.hacher("");
            assert false : "Hacher chaîne vide aurait dû lever une exception";
        } catch (IllegalArgumentException e) {
            // Attendu
        }
    }
}
