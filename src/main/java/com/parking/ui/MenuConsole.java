package com.parking.ui;

import com.parking.dao.PlaceParkingDAO;
import com.parking.dao.ReservationDAO;
import com.parking.dao.VehiculeDAO;
import com.parking.modele.parking.PlaceParking;
import com.parking.modele.parking.TypePlace;
import com.parking.modele.reservation.Reservation;
import com.parking.modele.utilisateur.*;
import com.parking.modele.parking.Parking;
import com.parking.service.AuthService;
import com.parking.service.CompteService;
import com.parking.service.LoueurService;
import com.parking.service.RechercheService;
import com.parking.service.ReservationService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

// Responsable : équipe
public class MenuConsole {
    private final Scanner scanner;
    private final AuthService authService;
    private final RechercheService rechercheService;
    private final ReservationService reservationService;
    private final VehiculeDAO vehiculeDAO;
    private final PlaceParkingDAO placeParkingDAO;
    private final ReservationDAO reservationDAO;
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public MenuConsole() {
        this.scanner = new Scanner(System.in);
        this.authService = new AuthService();
        this.rechercheService = new RechercheService();
        this.reservationService = new ReservationService();
        this.vehiculeDAO = new VehiculeDAO();
        this.placeParkingDAO = new PlaceParkingDAO();
        this.reservationDAO = new ReservationDAO();
    }

    private final CompteService compteService = new CompteService();
    private final LoueurService loueurService = new LoueurService();

    public void demarrer() {
        boolean continuer = true;
        while (continuer) {
            System.out.println("\n=== GESTION DE PARKING COLLABORATIF ===");
            System.out.println("1. Se connecter");
            System.out.println("2. S'inscrire");
            System.out.println("3. Quitter");
            System.out.print("Choix : ");

            String choix = scanner.nextLine().trim();
            switch (choix) {
                case "1":
                    menuConnexion();
                    break;
                case "2":
                    menuInscription();
                    break;
                case "3":
                    continuer = false;
                    System.out.println("Au revoir !");
                    break;
                default:
                    System.out.println("Choix invalide.");
            }
        }
    }

    private void menuConnexion() {
        System.out.print("Email : ");
        String email = scanner.nextLine().trim();
        System.out.print("Mot de passe : ");
        String mdp = scanner.nextLine().trim();

        Utilisateur user;
        try {
            user = authService.connexion(email, mdp);
        } catch (Exception e) {
            System.out.println("Identifiants incorrects.");
            return;
        }

        System.out.println("Bienvenue, " + user.getPrenom() + " " + user.getNom() + " !");
        if (user instanceof Administrateur) {
            menuAdmin((Administrateur) user);
        } else if (user instanceof Loueur) {
            menuLoueur((Loueur) user);
        } else {
            menuConducteur(user);
        }
    }

    private void menuInscription() {
        System.out.print("Nom : ");
        String nom = scanner.nextLine().trim();
        System.out.print("Prénom : ");
        String prenom = scanner.nextLine().trim();
        System.out.print("Email : ");
        String email = scanner.nextLine().trim();
        System.out.print("Mot de passe : ");
        String mdp = scanner.nextLine().trim();
        System.out.print("Téléphone : ");
        String tel = scanner.nextLine().trim();
        System.out.println("Rôle : 1. Conducteur | 2. Loueur | 3. Admin");
        System.out.print("Choix rôle : ");
        String roleChoix = scanner.nextLine().trim();

        String role = "CONDUCTEUR";
        if ("2".equals(roleChoix)) role = "LOUEUR";
        else if ("3".equals(roleChoix)) role = "ADMIN";

        try {
            Utilisateur cree = authService.inscription(nom, prenom, email, mdp, tel, role);
            if (cree != null) {
                System.out.println("Compte créé avec succès ! Vous pouvez maintenant vous connecter.");
            } else {
                System.out.println("Erreur lors de la création du compte.");
            }
        } catch (Exception e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private void menuConducteur(Utilisateur conducteur) {
        boolean continuer = true;
        while (continuer) {
            System.out.println("\n--- MENU CONDUCTEUR ---");
            System.out.println("1. Rechercher et réserver une place");
            System.out.println("2. Consulter mes réservations");
            System.out.println("3. Ajouter un véhicule");
            System.out.println("4. Déconnexion");
            System.out.print("Choix : ");

            String choix = scanner.nextLine().trim();
            switch (choix) {
                case "1":
                    rechercherEtReserver(conducteur);
                    break;
                case "2":
                    consulterReservations(conducteur);
                    break;
                case "3":
                    ajouterVehicule(conducteur);
                    break;
                case "4":
                    authService.deconnexion();
                    continuer = false;
                    break;
                default:
                    System.out.println("Choix invalide.");
            }
        }
    }

    private void menuLoueur(Loueur loueur) {
        boolean continuer = true;
        while (continuer) {
            System.out.println("\n--- MENU LOUEUR ---");
            System.out.println("1. Publier / Ajouter une place de parking");
            System.out.println("2. Consulter mes places");
            System.out.println("3. Consulter mes revenus");
            System.out.println("4. Déconnexion");
            System.out.print("Choix : ");

            String choix = scanner.nextLine().trim();
            switch (choix) {
                case "1":
                    publierPlace(loueur);
                    break;
                case "2":
                    List<PlaceParking> places = placeParkingDAO.trouverParLoueur(loueur.getIdUtilisateur());
                    System.out.println("Places enregistrées (" + places.size() + ") :");
                    for (PlaceParking p : places) {
                        System.out.println("- Place #" + p.getIdPlace() + " (" + p.getNumero() + ") Type: " + p.getTypePlace() + " - " + p.getTarifHoraire() + " €/h");
                    }
                    break;
                case "3":
                    System.out.println("Revenus totaux : " + loueur.getRevenusTotaux() + " €");
                    break;
                case "4":
                    authService.deconnexion();
                    continuer = false;
                    break;
                default:
                    System.out.println("Choix invalide.");
            }
        }
    }

    private void menuAdmin(Administrateur admin) {
        boolean continuer = true;
        while (continuer) {
            System.out.println("\n--- MENU ADMINISTRATEUR ---");
            System.out.println("1. Voir toutes les places");
            System.out.println("2. Déconnexion");
            System.out.print("Choix : ");

            String choix = scanner.nextLine().trim();
            switch (choix) {
                case "1":
                    List<PlaceParking> toutes = placeParkingDAO.trouverToutes();
                    System.out.println("Toutes les places (" + toutes.size() + ") :");
                    for (PlaceParking p : toutes) {
                        System.out.println("- #" + p.getIdPlace() + " N°: " + p.getNumero() + " Type: " + p.getTypePlace() + " Tarif: " + p.getTarifHoraire() + " €/h");
                    }
                    break;
                case "2":
                    authService.deconnexion();
                    continuer = false;
                    break;
                default:
                    System.out.println("Choix invalide.");
            }
        }
    }

    private void rechercherEtReserver(Utilisateur conducteur) {
        System.out.print("Zone / Ville / Adresse : ");
        String zone = scanner.nextLine().trim();
        System.out.print("Date de début (yyyy-MM-dd HH:mm) : ");
        String dateStr = scanner.nextLine().trim();
        System.out.print("Durée en heures : ");
        int duree = Integer.parseInt(scanner.nextLine().trim());

        System.out.println("Type de véhicule : 1. THERMIQUE | 2. ELECTRIQUE | 3. CAMION");
        String typeChoix = scanner.nextLine().trim();
        TypeVehicule typeV = TypeVehicule.THERMIQUE;
        if ("2".equals(typeChoix)) typeV = TypeVehicule.ELECTRIQUE;
        else if ("3".equals(typeChoix)) typeV = TypeVehicule.CAMION;

        try {
            LocalDateTime debut = LocalDateTime.parse(dateStr, formatter);
            List<PlaceParking> libres = rechercheService.chercherPlacesLibres(zone, debut, duree, typeV);
            if (libres.isEmpty()) {
                System.out.println("Aucune place disponible trouvée pour ces critères.");
                return;
            }

            System.out.println("\nPlaces disponibles :");
            for (int i = 0; i < libres.size(); i++) {
                PlaceParking p = libres.get(i);
                System.out.println((i + 1) + ". Place N° " + p.getNumero() + " (" + p.getTypePlace() + ") - " + p.getTarifHoraire() + " €/h (Total: " + p.calculerPrix(duree) + " €)");
            }

            System.out.print("Sélectionnez le numéro de la place à réserver (ou 0 pour annuler) : ");
            int index = Integer.parseInt(scanner.nextLine().trim()) - 1;
            if (index >= 0 && index < libres.size()) {
                PlaceParking placeChoisie = libres.get(index);
                List<Vehicule> vehicules = vehiculeDAO.trouverParUtilisateur(conducteur.getIdUtilisateur());
                if (vehicules.isEmpty()) {
                    System.out.println("Veuillez d'abord enregistrer un véhicule avant de réserver.");
                    return;
                }

                Vehicule vehiculeChoisi = vehicules.get(0);
                System.out.print("Mode de paiement (ex: CARTE_BANCAIRE) : ");
                String modePaiement = scanner.nextLine().trim();

                Reservation res = reservationService.reserver(conducteur, vehiculeChoisi, placeChoisie, debut, debut.plusHours(duree), modePaiement);
                if (res != null) {
                    System.out.println("Réservation confirmée ! ID Réservation : " + res.getIdReservation() + ", Montant : " + res.getPrixTotal() + " €");
                }
            }
        } catch (Exception e) {
            System.out.println("Erreur lors de la réservation : " + e.getMessage());
        }
    }

    private void consulterReservations(Utilisateur conducteur) {
        List<Reservation> list = reservationDAO.trouverParUtilisateur(conducteur.getIdUtilisateur());
        System.out.println("Mes réservations (" + list.size() + ") :");
        for (Reservation r : list) {
            System.out.println("- Réservation #" + r.getIdReservation() + " du " + r.getDateDebut() + " au " + r.getDateFin() + " | Statut: " + r.getStatut() + " | Total: " + r.getPrixTotal() + " €");
        }
    }

    private void ajouterVehicule(Utilisateur conducteur) {
        System.out.print("Immatriculation : ");
        String immat = scanner.nextLine().trim();
        System.out.print("Marque : ");
        String marque = scanner.nextLine().trim();
        System.out.print("Modèle : ");
        String modele = scanner.nextLine().trim();
        System.out.println("Type : 1. THERMIQUE | 2. ELECTRIQUE | 3. CAMION");
        String t = scanner.nextLine().trim();
        TypeVehicule type = TypeVehicule.THERMIQUE;
        if ("2".equals(t)) type = TypeVehicule.ELECTRIQUE;
        else if ("3".equals(t)) type = TypeVehicule.CAMION;

        try {
            compteService.ajouterVehicule(conducteur, immat, marque, modele, type);
            System.out.println("Véhicule ajouté avec succès !");
        } catch (Exception e) {
            System.out.println("Erreur lors de l'ajout du véhicule : " + e.getMessage());
        }
    }

    private void publierPlace(Loueur loueur) {
        System.out.print("Numéro de la place : ");
        String num = scanner.nextLine().trim();
        System.out.println("Type : 1. STANDARD | 2. ELECTRIQUE | 3. CAMION");
        String t = scanner.nextLine().trim();
        TypePlace type = TypePlace.STANDARD;
        if ("2".equals(t)) type = TypePlace.ELECTRIQUE;
        else if ("3".equals(t)) type = TypePlace.CAMION;

        System.out.print("Tarif horaire (€) : ");
        double tarif = Double.parseDouble(scanner.nextLine().trim());

        System.out.print("Nom du parking : ");
        String nomParking = scanner.nextLine().trim();
        System.out.print("Adresse du parking : ");
        String adresse = scanner.nextLine().trim();

        try {
            Parking parking = new Parking(0, nomParking, adresse, 0, 0);
            PlaceParking place = loueurService.creerPlace(loueur, null, parking, num, type, tarif);
            System.out.println("Place publiée (ID: " + place.getIdPlace() + "), en attente de validation par un administrateur.");
        } catch (Exception e) {
            System.out.println("Erreur lors de la publication de la place : " + e.getMessage());
        }
    }
}
