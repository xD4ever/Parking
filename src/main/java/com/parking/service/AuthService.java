package com.parking.service;

import com.parking.dao.ConnexionBD;
import com.parking.dao.UtilisateurDAO;
import com.parking.modele.utilisateur.Administrateur;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.Hacheur;

import java.util.regex.Pattern;

/**
 * Inscription et connexion sécurisées (cahier des charges 2.3.1 et 6.3).
 * Responsable : Malek
 */
public class AuthService {
    public static final String MESSAGE_IDENTIFIANTS = "Identifiants incorrects";
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    /** Empreinte factice : on vérifie quand même un mot de passe si l'email n'existe pas (même temps de réponse). */
    private static final String HACHE_FACTICE = Hacheur.hacher("mot-de-passe-factice");

    private final UtilisateurDAO utilisateurDAO;
    private Utilisateur utilisateurConnecte; // utilisé uniquement par MenuConsole

    public AuthService() {
        this(new UtilisateurDAO());
    }

    public AuthService(UtilisateurDAO utilisateurDAO) {
        this.utilisateurDAO = utilisateurDAO;
    }

    /**
     * Crée un compte CONDUCTEUR ou LOUEUR (jamais ADMIN depuis l'API).
     * Le mot de passe est haché avec bcrypt (sel aléatoire inclus dans l'empreinte).
     */
    public Utilisateur inscription(String nom, String prenom, String email, String motDePasse, String telephone, String role) {
        String roleFinal = role == null || role.isBlank() ? "CONDUCTEUR" : role.trim().toUpperCase();
        if (!roleFinal.equals("CONDUCTEUR") && !roleFinal.equals("LOUEUR")) {
            throw ErreurMetier.invalide("ROLE_INVALIDE", "Le rôle doit être CONDUCTEUR ou LOUEUR");
        }
        return creerCompte(nom, prenom, email, motDePasse, telephone, roleFinal);
    }

    /** Vérifie l'email et le mot de passe. Message neutre en cas d'échec. */
    public Utilisateur connexion(String email, String motDePasse) {
        if (email == null || motDePasse == null) {
            throw ErreurMetier.nonAuthentifie("IDENTIFIANTS_INCORRECTS", MESSAGE_IDENTIFIANTS);
        }
        Utilisateur u = ConnexionBD.avec(conn -> utilisateurDAO.trouverParEmail(conn, normaliserEmail(email)));
        String hache = u != null ? u.getMotDePasseHache() : HACHE_FACTICE;
        boolean ok = Hacheur.verifier(motDePasse, hache);
        if (u == null || !ok) {
            throw ErreurMetier.nonAuthentifie("IDENTIFIANTS_INCORRECTS", MESSAGE_IDENTIFIANTS);
        }
        this.utilisateurConnecte = u;
        return u;
    }

    public Utilisateur trouverParId(int id) {
        return ConnexionBD.avec(conn -> utilisateurDAO.trouverParId(conn, id));
    }

    /** Crée le compte administrateur au démarrage s'il n'existe pas encore. */
    public void creerAdminSiAbsent(String email, String motDePasse) {
        if (email == null || motDePasse == null) {
            return;
        }
        Utilisateur existant = ConnexionBD.avec(conn -> utilisateurDAO.trouverParEmail(conn, normaliserEmail(email)));
        if (existant == null) {
            creerCompte("Admin", "Plateforme", email, motDePasse, null, "ADMIN");
        }
    }

    private Utilisateur creerCompte(String nom, String prenom, String email, String motDePasse, String telephone, String role) {
        if (estVide(nom) || estVide(prenom)) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "Le nom et le prénom sont obligatoires");
        }
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw ErreurMetier.invalide("EMAIL_INVALIDE", "Adresse email invalide");
        }
        if (motDePasse == null || motDePasse.length() < 8) {
            throw ErreurMetier.invalide("MOT_DE_PASSE_TROP_COURT", "Le mot de passe doit contenir au moins 8 caractères");
        }
        String emailNormalise = normaliserEmail(email);
        String hache = Hacheur.hacher(motDePasse);

        Utilisateur u;
        if (role.equals("LOUEUR")) {
            u = new Loueur(0, nom.trim(), prenom.trim(), emailNormalise, hache, telephone, null, 0.0);
        } else if (role.equals("ADMIN")) {
            u = new Administrateur(0, nom.trim(), prenom.trim(), emailNormalise, hache, telephone, null);
        } else {
            u = new Utilisateur(0, nom.trim(), prenom.trim(), emailNormalise, hache, telephone, null, "CONDUCTEUR");
        }

        return ConnexionBD.avec(conn -> {
            if (utilisateurDAO.trouverParEmail(conn, emailNormalise) != null) {
                throw ErreurMetier.conflit("EMAIL_DEJA_UTILISE", "Un compte existe déjà avec cet email", null);
            }
            utilisateurDAO.creer(conn, u);
            return u;
        });
    }

    private static String normaliserEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static boolean estVide(String s) {
        return s == null || s.isBlank();
    }

    // --- Utilisé par MenuConsole (session locale) ---

    public void deconnexion() {
        this.utilisateurConnecte = null;
    }

    public Utilisateur getUtilisateurConnecte() {
        return utilisateurConnecte;
    }

    public boolean estConnecte() {
        return utilisateurConnecte != null;
    }
}
