package com.example.fixedapp.service;

import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

// Esta classe representa um "serviço contratado"
public class Job {
    private String jobId;          // O ID do próprio documento
    private String serviceId;      // ID do serviço (da coleção 'services')
    private String providerId;     // ID do prestador
    private String clientId;       // ID do cliente
    private String providerName;
    private String clientName;
    private String serviceTitle;
    private String chatRoomId;     // Link para a sala de chat

    // O campo mais importante para o fluxo de avaliação
    private String status;         // "Iniciado", "Concluido_Pelo_Cliente", "Concluido_Pelo_Prestador", "Finalizado"

    private boolean clientHasRated;   // true/false
    private boolean providerHasRated; // true/false

    private Date timestamp;

    // Construtor vazio
    public Job() {}

    // --- Getters e Setters ---

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }

    public String getServiceId() { return serviceId; }
    public void setServiceId(String serviceId) { this.serviceId = serviceId; }

    public String getProviderId() { return providerId; }
    public void setProviderId(String providerId) { this.providerId = providerId; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getProviderName() { return providerName; }
    public void setProviderName(String providerName) { this.providerName = providerName; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getServiceTitle() { return serviceTitle; }
    public void setServiceTitle(String serviceTitle) { this.serviceTitle = serviceTitle; }

    public String getChatRoomId() { return chatRoomId; }
    public void setChatRoomId(String chatRoomId) { this.chatRoomId = chatRoomId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isClientHasRated() { return clientHasRated; }
    public void setClientHasRated(boolean clientHasRated) { this.clientHasRated = clientHasRated; }

    public boolean isProviderHasRated() { return providerHasRated; }
    public void setProviderHasRated(boolean providerHasRated) { this.providerHasRated = providerHasRated; }

    @ServerTimestamp
    public Date getTimestamp() { return timestamp; }
    public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }
}