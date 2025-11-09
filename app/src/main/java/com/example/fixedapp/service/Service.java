package com.example.fixedapp.service;

import java.util.ArrayList;

public class Service {

    // Nomes das variáveis devem bater EXATAMENTE com os nomes no Firestore
    private String title;
    private String providerId;
    private String providerName;
    private String description;
    private ArrayList<String> serviceTypes;
    private double rating;
    private int totalRatings;
    private long timestamp; // <-- CAMPO QUE FALTAVA

    private String documentId; // ID local, não vem do Firestore

    // Construtor vazio (obrigatório)
    public Service() {}

    // Getters (métodos para "pegar" os dados)
    public String getTitle() { return title; }
    public String getProviderId() { return providerId; }
    public String getProviderName() { return providerName; }
    public String getDescription() { return description; }
    public ArrayList<String> getServiceTypes() { return serviceTypes; }
    public double getRating() { return rating; }
    public int getTotalRatings() { return totalRatings; }
    public long getTimestamp() { return timestamp; } // <-- GETTER QUE FALTAVA
    public String getDocumentId() { return documentId; }

    // Setters (métodos para "definir" os dados)
    public void setTitle(String title) { this.title = title; }
    public void setProviderId(String providerId) { this.providerId = providerId; }
    public void setProviderName(String providerName) { this.providerName = providerName; }
    public void setDescription(String description) { this.description = description; }
    public void setServiceTypes(ArrayList<String> serviceTypes) { this.serviceTypes = serviceTypes; }
    public void setRating(double rating) { this.rating = rating; }
    public void setTotalRatings(int totalRatings) { this.totalRatings = totalRatings; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; } // <-- SETTER QUE FALTAVA
    public void setDocumentId(String documentId) { this.documentId = documentId; }
}