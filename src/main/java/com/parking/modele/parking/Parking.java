package com.parking.modele.parking;

import java.util.ArrayList;
import java.util.List;

// Responsable : Mohamed
public class    Parking {
    private int idParking;
    private String nom;
    private String adresse;
    private double latitude;
    private double longitude;
    private List<PlaceParking> places;

    public Parking() {
        this.places = new ArrayList<>();
    }

    public Parking(int idParking, String nom, String adresse, double latitude, double longitude) {
        this.idParking = idParking;
        this.nom = nom;
        this.adresse = adresse;
        this.latitude = latitude;
        this.longitude = longitude;
        this.places = new ArrayList<>();
    }

    public List<PlaceParking> getPlacesDisponibles() {
        List<PlaceParking> dispo = new ArrayList<>();
        if (places != null) {
            for (PlaceParking p : places) {
                if (p.isActif() && p.getDisponibilites() != null && !p.getDisponibilites().isEmpty()) {
                    dispo.add(p);
                }
            }
        }
        return dispo;
    }

    public void ajouterPlace(PlaceParking place) {
        if (place != null && !places.contains(place)) {
            places.add(place);
            place.setParking(this);
        }
    }

    // Getters et Setters
    public int getIdParking() {
        return idParking;
    }

    public void setIdParking(int idParking) {
        this.idParking = idParking;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public List<PlaceParking> getPlaces() {
        return places;
    }

    public void setPlaces(List<PlaceParking> places) {
        this.places = places;
    }
}
