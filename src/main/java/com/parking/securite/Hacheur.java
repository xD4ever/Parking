package com.parking.securite;

import org.mindrot.jbcrypt.BCrypt;

// Responsable : Malek
public class Hacheur {

    public static String genererSel() {
        return BCrypt.gensalt(12);
    }

    public static String hacher(String motDePasse) {
        if (motDePasse == null || motDePasse.isEmpty()) {
            throw new IllegalArgumentException("Le mot de passe ne peut pas être vide");
        }
        return BCrypt.hashpw(motDePasse, genererSel());
    }

    public static String hacher(String motDePasse, String sel) {
        if (motDePasse == null || sel == null) {
            throw new IllegalArgumentException("Le mot de passe et le sel ne peuvent pas être nuls");
        }
        return BCrypt.hashpw(motDePasse, sel);
    }

    public static boolean verifier(String motDePasse, String motDePasseHache) {
        if (motDePasse == null || motDePasseHache == null || motDePasseHache.isEmpty()) {
            return false;
        }
        try {
            return BCrypt.checkpw(motDePasse, motDePasseHache);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
