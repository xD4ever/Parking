package com.parking.service;

import com.parking.dao.ConnexionBD;
import com.parking.dao.ReservationDAO;
import com.parking.dao.VehiculeDAO;
import com.parking.modele.utilisateur.Immatriculation;
import com.parking.modele.utilisateur.TypeVehicule;
import com.parking.modele.utilisateur.Utilisateur;
import com.parking.modele.utilisateur.Vehicule;

import java.util.List;

/**
 * Gestion des véhicules du conducteur connecté.
 * Responsable : Malek
 */
public class CompteService {
    private final VehiculeDAO vehiculeDAO = new VehiculeDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    public List<Vehicule> mesVehicules(Utilisateur u) {
        return ConnexionBD.avec(conn -> vehiculeDAO.trouverParUtilisateur(conn, u.getIdUtilisateur()));
    }

    public Vehicule ajouterVehicule(Utilisateur u, String immatriculation, String marque, String modele, TypeVehicule type) {
        String immat = Immatriculation.normaliser(immatriculation);
        if (immat == null) {
            throw ErreurMetier.invalide("IMMATRICULATION_INVALIDE", Immatriculation.MESSAGE);
        }
        if (marque == null || marque.isBlank() || modele == null || modele.isBlank() || type == null) {
            throw ErreurMetier.invalide("CHAMP_OBLIGATOIRE", "Marque, modèle et type de véhicule sont obligatoires");
        }
        Vehicule v = new Vehicule(immat, marque.trim(), modele.trim(), type, u);
        return ConnexionBD.avec(conn -> {
            if (vehiculeDAO.trouverParImmatriculation(conn, immat) != null) {
                throw ErreurMetier.conflit("VEHICULE_EXISTANT", "Ce véhicule est déjà enregistré", null);
            }
            vehiculeDAO.creer(conn, v);
            return v;
        });
    }

    public void supprimerVehicule(Utilisateur u, String immatriculation) {
        String immat = normaliser(immatriculation);
        ConnexionBD.avec(conn -> {
            Vehicule v = vehiculeDAO.trouverParImmatriculation(conn, immat);
            if (v == null || v.getProprietaire().getIdUtilisateur() != u.getIdUtilisateur()) {
                throw ErreurMetier.introuvable("VEHICULE_INTROUVABLE", "Véhicule introuvable");
            }
            if (reservationDAO.vehiculeAReservationActive(conn, immat)) {
                throw ErreurMetier.conflit("VEHICULE_RESERVE",
                        "Ce véhicule a une réservation en cours ou à venir : annulez-la d'abord", null);
            }
            vehiculeDAO.supprimer(conn, immat);
            return null;
        });
    }

    /**
     * "ab 123 cd" -> "AB-123-CD" (forme enregistrée). Une plaque qui ne suit pas le format français, enregistrée
     * avant ce contrôle, est seulement mise en majuscules : on peut toujours la retrouver pour la supprimer.
     */
    public static String normaliser(String immatriculation) {
        if (immatriculation == null) {
            return "";
        }
        String forme = Immatriculation.normaliser(immatriculation);
        return forme != null ? forme : immatriculation.trim().toUpperCase().replace(' ', '-');
    }
}
