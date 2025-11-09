package com.example.fixedapp.chat;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class Message {

    // 1. O tipo da mensagem: "TEXT", "IMAGE", ou "LOCATION"
    private String type;

    // 2. O conteúdo principal
    private String text; // Para TEXT: a mensagem. Para IMAGE: a URL da foto.

    // 3. Dados de quem enviou e quando
    private String senderId;
    private Date timestamp;

    // 4. Dados de Localização
    private double latitude;
    private double longitude;

    // Construtor vazio (obrigatório)
    public Message() {}

    // Construtor para mensagens de TEXTO
    public Message(String text, String senderId, String type) {
        this.text = text;
        this.senderId = senderId;
        this.type = type;
    }

    // Construtor para mensagens de LOCALIZAÇÃO
    public Message(String senderId, String type, double latitude, double longitude) {
        this.text = "Localização compartilhada"; // Texto padrão
        this.senderId = senderId;
        this.type = type;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    // --- Getters e Setters ---

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }

    @ServerTimestamp
    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}