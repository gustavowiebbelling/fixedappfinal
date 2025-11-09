package com.example.fixedapp.chat;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;
import java.util.List;
import java.util.Map;

public class ChatRoom {

    private List<String> participantIds;
    private Map<String, String> participantNames;
    private Map<String, String> participantPhotos;
    private String lastMessage;
    private Date timestamp;

    // --- NOVO CAMPO ADICIONADO ---
    // Vai guardar (ex: "userId_A": 2, "userId_B": 0)
    private Map<String, Long> unreadCounts;

    private String chatRoomId;

    public ChatRoom() {} // Construtor vazio

    // --- Getters e Setters ---

    public List<String> getParticipantIds() { return participantIds; }
    public void setParticipantIds(List<String> participantIds) { this.participantIds = participantIds; }

    public Map<String, String> getParticipantNames() { return participantNames; }
    public void setParticipantNames(Map<String, String> participantNames) { this.participantNames = participantNames; }

    public Map<String, String> getParticipantPhotos() { return participantPhotos; }
    public void setParticipantPhotos(Map<String, String> participantPhotos) { this.participantPhotos = participantPhotos; }

    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }

    @ServerTimestamp
    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }

    // --- NOVOS GETTERS E SETTERS ---
    public Map<String, Long> getUnreadCounts() { return unreadCounts; }
    public void setUnreadCounts(Map<String, Long> unreadCounts) { this.unreadCounts = unreadCounts; }

    public String getChatRoomId() { return chatRoomId; }
    public void setChatRoomId(String chatRoomId) { this.chatRoomId = chatRoomId; }
}