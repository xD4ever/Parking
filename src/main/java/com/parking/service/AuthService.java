package com.parking.service;

import com.parking.dao.ConnexionBD;
import com.parking.dao.UtilisateurDAO;
import com.parking.modele.utilisateur.Administrateur;
import com.parking.modele.utilisateur.Loueur;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.securite.Hacheur;
import com.parking.securite.RegleMotDePasse;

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
        return u;
    }

    /**
     * Suppression de son propre compte (droit à l'effacement, RGPD) : véhicules, places et réservations partent avec.
     * Le mot de passe est redemandé ; un administrateur ne peut pas supprimer son compte ainsi.
     * Refusé tant qu'une réservation est en cours ou à venir (la sienne, ou celle d'un conducteur sur une de ses places) :
     * la suppression en cascade ferait disparaître sans remboursement des réservations payées.
     */
    public void supprimerMonCompte(Utilisateur u, String motDePasse) {
        if ("ADMIN".equals(u.getRole())) {
            throw ErreurMetier.regle("SUPPRESSION_IMPOSSIBLE", "Un compte administrateur ne peut pas être supprimé depuis l'application");
        }
        Utilisateur enBase = ConnexionBD.avec(conn -> utilisateurDAO.trouverParId(conn, u.getIdUtilisateur()));
        if (enBase == null || motDePasse == null || !Hacheur.verifier(motDePasse, enBase.getMotDePasseHache())) {
            throw ErreurMetier.nonAuthentifie("IDENTIFIANTS_INCORRECTS", "Mot de passe incorrect");
        }
        ConnexionBD.enTransaction(conn -> {
            if (utilisateurDAO.aDesReservationsActives(conn, u.getIdUtilisateur())) {
                throw ErreurMetier.regle("RESERVATIONS_EN_COURS", "Tu as des réservations en cours ou à venir "
                        + "(comme conducteur ou sur tes places). Annule-les ou attends leur fin avant de supprimer ton compte.");
            }
            return utilisateurDAO.supprimer(conn, u.getIdUtilisateur());
        });
    }

    /** Email tel qu'il est enregistré (sans espaces, en minuscules) ; chaîne vide si absent. */
    public static String normaliser(String email) {
        return email == null ? "" : normaliserEmail(email);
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
            String probleme = RegleMotDePasse.probleme(motDePasse);
            if (probleme != null) {
                throw new IllegalStateException("ADMIN_MOT_DE_PASSE refusé (" + probleme.toLowerCase() + ") : "
                        + RegleMotDePasse.DESCRIPTION + ".");
            }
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
        String probleme = RegleMotDePasse.probleme(motDePasse);
        if (probleme != null) {
            throw new ErreurMetier(400, "MOT_DE_PASSE_FAIBLE", "Mot de passe trop faible : " + probleme.toLowerCase()
                    + " (" + RegleMotDePasse.DESCRIPTION + ")", java.util.Map.of("exigence", probleme));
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
}
