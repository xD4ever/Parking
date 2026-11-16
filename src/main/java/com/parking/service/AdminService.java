package com.parking.service;

import com.parking.dao.ConnexionBD;
import com.parking.dao.PlaceParkingDAO;
import com.parking.dao.UtilisateurDAO;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.StatutValidation;
import com.parking.modele.utilisateur.Utilisateur;

import java.util.List;
import java.util.Map;

/**
 * Modération : validation des places, suppression d'utilisateurs.
 * Responsable : Malek
 */
public class AdminService {
    private final PlaceParkingDAO placeDAO = new PlaceParkingDAO();
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();

    /** aValider = true : seulement les places EN_VERIFICATION ; sinon toutes. */
    public List<PlaceParking> places(boolean aValider) {
        return ConnexionBD.avec(conn -> aValider
                ? placeDAO.trouverParStatut(conn, StatutValidation.EN_VERIFICATION)
                : placeDAO.trouverToutes(conn));
    }

    /** decision = VALIDEE ou REFUSEE. */
    public PlaceParking validerPlace(int idPlace, StatutValidation decision) {
        if (decision == null || decision == StatutValidation.EN_VERIFICATION) {
            throw ErreurMetier.invalide("DECISION_INVALIDE", "La décision doit être VALIDEE ou REFUSEE");
        }
        return ConnexionBD.enTransaction(conn -> {
            PlaceParking place = placeDAO.verrouiller(conn, idPlace);
            if (place == null) {
                throw ErreurMetier.introuvable("PLACE_INTROUVABLE", "Place introuvable");
            }
            place.setStatutValidation(decision);
            placeDAO.mettreAJour(conn, place);
            return placeDAO.trouverParId(conn, idPlace);
        });
    }

    public Page<Utilisateur> utilisateurs(int page, int taille) {
        return ConnexionBD.avec(conn -> new Page<>(
                utilisateurDAO.lister(conn, taille, (page - 1) * taille), page, taille, utilisateurDAO.compter(conn)));
    }

    /** Supprime un utilisateur et toutes ses données (véhicules, places, réservations). */
    public void supprimerUtilisateur(Utilisateur admin, int idUtilisateur) {
        if (admin.getIdUtilisateur() == idUtilisateur) {
            throw ErreurMetier.regle("SUPPRESSION_IMPOSSIBLE", "Un administrateur ne peut pas supprimer son propre compte");
        }
        boolean supprime = ConnexionBD.avec(conn -> utilisateurDAO.supprimer(conn, idUtilisateur));
        if (!supprime) {
            throw ErreurMetier.introuvable("UTILISATEUR_INTROUVABLE", "Utilisateur introuvable");
        }
    }

    public Map<String, Integer> statistiques() {
        return ConnexionBD.avec(conn -> Map.of(
                "placesEnAttente", placeDAO.compterParStatut(conn, StatutValidation.EN_VERIFICATION),
                "placesActives", placeDAO.compterParStatut(conn, StatutValidation.VALIDEE),
                "utilisateurs", utilisateurDAO.compter(conn)));
    }
}
