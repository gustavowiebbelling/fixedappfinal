package com.example.fixedapp.service;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.fixedapp.MainActivity;
import com.example.fixedapp.R;
import com.example.fixedapp.chat.ChatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ServiceDetailActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private String serviceId, providerId, providerName, providerPhotoUrl = "";
    private String currentUserId, currentUserName, currentUserPhotoUrl = "";
    private TextView tvTitle, tvProviderName, tvDescription;
    private ImageView ivProfilePic, backButton;
    private LinearLayout starsLayout;
    private Button callButton;

    private static final String TAG = "ServiceDetail"; // Para logs


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_detail);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        if (mAuth.getCurrentUser() != null) {
            currentUserId = mAuth.getCurrentUser().getUid();
        } else {
            goToLogin();
            return;
        }

        tvTitle = findViewById(R.id.tvDetailTitle);
        tvProviderName = findViewById(R.id.tvDetailProviderName);
        tvDescription = findViewById(R.id.tvDetailDescription);
        ivProfilePic = findViewById(R.id.ivDetailProfilePic);
        starsLayout = findViewById(R.id.starsLayoutDetail);
        backButton = findViewById(R.id.backButton);
        callButton = findViewById(R.id.callButton);

        backButton.setOnClickListener(v -> finish());

        serviceId = getIntent().getStringExtra("SERVICE_ID");
        if (serviceId == null || serviceId.isEmpty()) {
            Toast.makeText(this, "Erro: Serviço não encontrado.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        loadServiceDetails();
        loadCurrentUserData(); // Carrega os dados do usuário logado (cliente)

        callButton.setOnClickListener(v -> {
            if (currentUserId.equals(providerId)) {
                Toast.makeText(this, "Você não pode iniciar um chat com você mesmo.", Toast.LENGTH_LONG).show();
                return;
            }
            if (currentUserName == null || currentUserName.isEmpty()) {
                Toast.makeText(this, "Erro ao carregar seus dados. Tente novamente.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Inicia o processo de 2 etapas: criar chat e criar job
            createChatRoomAndStartChat();
        });
    }

    /**
     * --- FUNÇÃO ATUALIZADA ---
     * 1. Cria/atualiza a Sala de Chat.
     * 2. Em caso de sucesso, cria o "Job" (contrato).
     * 3. Em caso de sucesso, abre a ChatActivity passando o JOB_ID.
     */
    private void createChatRoomAndStartChat() {
        String chatRoomId = createChatRoomId(currentUserId, providerId);
        DocumentReference chatRoomRef = db.collection("chat_rooms").document(chatRoomId);

        // 1. Dados da Sala de Chat
        Map<String, Object> chatRoomData = new HashMap<>();
        chatRoomData.put("participantIds", Arrays.asList(currentUserId, providerId));

        Map<String, String> names = new HashMap<>();
        names.put(currentUserId, currentUserName);
        names.put(providerId, providerName);
        chatRoomData.put("participantNames", names);

        Map<String, String> photos = new HashMap<>();
        photos.put(currentUserId, currentUserPhotoUrl);
        photos.put(providerId, providerPhotoUrl);
        chatRoomData.put("participantPhotos", photos);

        Map<String, Long> unreadCounts = new HashMap<>();
        unreadCounts.put(currentUserId, 0L);
        unreadCounts.put(providerId, 0L);
        chatRoomData.put("unreadCounts", unreadCounts);

        chatRoomData.put("lastMessage", "Conversa iniciada.");
        chatRoomData.put("timestamp", new Date());

        // Etapa 1: Tenta criar/atualizar a sala de chat
        chatRoomRef.set(chatRoomData, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Sala de chat criada/atualizada. Agora criando o Job.");

                    // Etapa 2: Se a sala de chat for criada, CRIE O JOB
                    DocumentReference jobRef = db.collection("jobs").document(); // Novo ID de Job

                    Map<String, Object> jobData = new HashMap<>();
                    jobData.put("jobId", jobRef.getId()); // Salva o próprio ID
                    jobData.put("serviceId", serviceId);
                    jobData.put("providerId", providerId);
                    jobData.put("clientId", currentUserId);
                    jobData.put("providerName", providerName);
                    jobData.put("clientName", currentUserName);
                    jobData.put("serviceTitle", tvTitle.getText().toString()); // Pega o título da tela
                    jobData.put("status", "Iniciado"); // Status inicial
                    jobData.put("timestamp", new Date());
                    jobData.put("clientHasRated", false); // Controle de avaliação
                    jobData.put("providerHasRated", false); // Controle de avaliação
                    jobData.put("chatRoomId", chatRoomId); // Link para a sala de chat

                    jobRef.set(jobData).addOnSuccessListener(jobVoid -> {
                        Log.d(TAG, "Job " + jobRef.getId() + " criado. Abrindo chat.");

                        // Etapa 3: Se TUDO deu certo, abre o Chat
                        Intent intent = new Intent(ServiceDetailActivity.this, ChatActivity.class);
                        intent.putExtra("PROVIDER_ID", providerId);
                        intent.putExtra("PROVIDER_NAME", providerName);
                        // --- PASSA O ID DO NOVO JOB ---
                        intent.putExtra("JOB_ID", jobRef.getId());
                        startActivity(intent);

                    }).addOnFailureListener(e -> {
                        Log.e(TAG, "Falha ao criar o Job.", e);
                        Toast.makeText(this, "Erro ao criar o Job.", Toast.LENGTH_SHORT).show();
                    });

                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Falha ao criar/atualizar sala de chat.", e);
                    Toast.makeText(this, "Erro ao iniciar chat.", Toast.LENGTH_SHORT).show();
                });
    }

    // Carrega os dados do usuário ATUAL (cliente)
    private void loadCurrentUserData() {
        if (currentUserId == null) return;
        db.collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                currentUserName = doc.getString("name");
                if (doc.contains("profileImageUrl")) {
                    currentUserPhotoUrl = doc.getString("profileImageUrl");
                }
            } else {
                Log.w(TAG, "Documento do usuário atual não encontrado.");
            }
        }).addOnFailureListener(e -> Log.e(TAG, "Falha ao buscar usuário atual", e));
    }

    // Carrega os dados do SERVIÇO
    private void loadServiceDetails() {
        DocumentReference serviceDocRef = db.collection("services").document(serviceId);
        serviceDocRef.get().addOnSuccessListener(document -> {
            if (document.exists()) {
                tvTitle.setText(document.getString("title"));
                providerName = document.getString("providerName");
                tvProviderName.setText(providerName);
                tvDescription.setText(document.getString("description"));
                providerId = document.getString("providerId");
                double rating = document.getDouble("rating");
                setRatingStars(starsLayout, rating);

                // Carrega a foto do PRESTADOR
                loadProviderProfilePic(providerId);
            }
        });
    }

    // Carrega a foto do PRESTADOR (dono do serviço)
    private void loadProviderProfilePic(String providerId) {
        if (providerId == null) return;
        db.collection("users").document(providerId).get().addOnSuccessListener(document -> {
            if (document.exists()) {
                if (document.contains("profileImageUrl")) {
                    providerPhotoUrl = document.getString("profileImageUrl");
                    Glide.with(this).load(providerPhotoUrl).circleCrop().placeholder(R.drawable.ic_profile).into(ivProfilePic);
                } else {
                    Glide.with(this).load(R.drawable.ic_profile).circleCrop().into(ivProfilePic);
                }
            }
        });
    }

    // Cria o ID da sala de chat (sem mudança)
    private String createChatRoomId(String userId1, String userId2) {
        if (userId1.compareTo(userId2) > 0) {
            return userId1 + "_" + userId2;
        } else {
            return userId2 + "_" + userId1;
        }
    }

    // Desenha as estrelas (sem mudança)
    private void setRatingStars(LinearLayout starsLayout, double rating) {
        starsLayout.removeAllViews();
        int starSize = (int) (20 * getResources().getDisplayMetrics().density);
        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(starSize, starSize);
            star.setLayoutParams(params);
            if (rating >= i) { star.setImageResource(R.drawable.ic_star_filled); }
            else if (rating >= (i - 0.5)) { star.setImageResource(R.drawable.ic_star_half); }
            else { star.setImageResource(R.drawable.ic_star_outline); }
            star.setColorFilter(ContextCompat.getColor(this, R.color.gold));
            starsLayout.addView(star);
        }
    }

    private void goToLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}