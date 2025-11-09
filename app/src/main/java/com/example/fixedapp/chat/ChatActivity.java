package com.example.fixedapp.chat;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View; // Importe o View
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.fixedapp.MainActivity;
import com.example.fixedapp.service.Job;
import com.example.fixedapp.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration; // Importe o ListenerRegistration
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ChatActivity extends AppCompatActivity {

    private String providerId, providerName, currentUserId, chatRoomId;

    // --- CAMPOS PARA O JOB ---
    private String jobId;
    private DocumentReference jobRef;
    private ListenerRegistration jobListener;
    private Job currentJob; // Para guardar o estado atual do Job
    private ImageView concludeButton, rateButton;
    private static final String TAG = "ChatActivity";
    // --- FIM DOS NOVOS CAMPOS ---

    private TextView tvChatTitle;
    private ImageView backButton, attachButton, locationButton, sendButton;
    private EditText messageEditText;
    private RecyclerView chatRecyclerView;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private FirebaseStorage storage;

    private ChatAdapter chatAdapter;
    private List<Message> messageList;

    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String> locationPermissionLauncher;
    private ActivityResultLauncher<String> photoPickerLauncher;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }
        currentUserId = currentUser.getUid();

        Intent intent = getIntent();
        providerId = intent.getStringExtra("PROVIDER_ID");
        providerName = intent.getStringExtra("PROVIDER_NAME");
        chatRoomId = createChatRoomId(currentUserId, providerId);

        // --- RECEBENDO O JOB_ID ---
        jobId = intent.getStringExtra("JOB_ID");

        // --- Encontra Views ---
        tvChatTitle = findViewById(R.id.tvChatTitle);
        backButton = findViewById(R.id.backButton);
        attachButton = findViewById(R.id.attachButton);
        locationButton = findViewById(R.id.locationButton);
        sendButton = findViewById(R.id.sendButton);
        messageEditText = findViewById(R.id.messageEditText);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);

        // --- Encontra os NOVOS BOTÕES ---
        concludeButton = findViewById(R.id.concludeButton);
        rateButton = findViewById(R.id.rateButton);

        tvChatTitle.setText(providerName != null ? providerName : "Chat");

        setupRecyclerView();
        registerLaunchers();

        // --- Lógica dos Botões ---
        backButton.setOnClickListener(v -> finish());

        sendButton.setOnClickListener(v -> {
            String messageText = messageEditText.getText().toString().trim();
            if (!messageText.isEmpty()) {
                sendMessage("TEXT", messageText, 0, 0);
            }
        });

        // Essas funções ESTÃO AQUI (registerLaunchers, checkLocationPermissionAndShare)
        locationButton.setOnClickListener(v -> checkLocationPermissionAndShare());
        attachButton.setOnClickListener(v -> photoPickerLauncher.launch("image/*"));

        listenForMessages();

        // --- INICIA O LISTENER DO JOB ---
        if (jobId != null && !jobId.isEmpty()) {
            listenToJobStatus();
        }
    }

    /**
     * Ouve em tempo real as mudanças no documento do Job
     */
    private void listenToJobStatus() {
        Log.d(TAG, "Iniciando listener para o Job ID: " + jobId);
        jobRef = db.collection("jobs").document(jobId);

        jobListener = jobRef.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.w(TAG, "Erro ao ouvir o Job.", error);
                return;
            }

            if (snapshot != null && snapshot.exists()) {
                Log.d(TAG, "Dados do Job recebidos: " + snapshot.getData());
                currentJob = snapshot.toObject(Job.class); // Salva o Job atual
                updateUiBasedOnJobStatus(currentJob); // Atualiza os botões
            } else {
                Log.w(TAG, "Documento do Job não encontrado (ID: " + jobId + ")");
            }
        });
    }

    /**
     * Mostra/Esconde os botões "Concluir" e "Avaliar" baseado no status
     */
    private void updateUiBasedOnJobStatus(Job job) {
        if (job == null || job.getStatus() == null) {
            concludeButton.setVisibility(View.GONE);
            rateButton.setVisibility(View.GONE);
            return;
        }

        String status = job.getStatus();

        concludeButton.setVisibility(View.GONE);
        rateButton.setVisibility(View.GONE);

        boolean souCliente = currentUserId.equals(job.getClientId());
        boolean souPrestador = currentUserId.equals(job.getProviderId());

        switch (status) {
            case "Iniciado":
                concludeButton.setVisibility(View.VISIBLE);
                break;

            case "Concluido_Pelo_Cliente":
                if (souPrestador) {
                    concludeButton.setVisibility(View.VISIBLE);
                }
                break;

            case "Concluido_Pelo_Prestador":
                if (souCliente) {
                    concludeButton.setVisibility(View.VISIBLE);
                }
                break;

            case "Finalizado":
                if (souCliente && !job.isClientHasRated()) {
                    rateButton.setVisibility(View.VISIBLE);
                } else if (souPrestador && !job.isProviderHasRated()) {
                    rateButton.setVisibility(View.VISIBLE);
                }
                break;
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        clearMyUnreadCount();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (jobListener != null) {
            jobListener.remove();
        }
    }

    // --- Funções de Anexo e Localização ---

    private void registerLaunchers() {
        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        getDeviceLocationAndSend();
                    } else {
                        Toast.makeText(this, "Permissão de localização negada.", Toast.LENGTH_SHORT).show();
                    }
                });

        photoPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        uploadImageToStorage(uri);
                    }
                });
    }

    private void checkLocationPermissionAndShare() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getDeviceLocationAndSend();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    @SuppressLint("MissingPermission")
    private void getDeviceLocationAndSend() {
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        double latitude = location.getLatitude();
                        double longitude = location.getLongitude();
                        sendMessage("LOCATION", "Localização Compartilhada", latitude, longitude);
                    } else {
                        Toast.makeText(this, "Não foi possível obter a localização. Tente novamente.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void uploadImageToStorage(Uri imageUri) {
        Toast.makeText(this, "Enviando imagem...", Toast.LENGTH_SHORT).show();
        String fileName = UUID.randomUUID().toString() + ".jpg";
        StorageReference storageRef = storage.getReference()
                .child("chat_images")
                .child(chatRoomId)
                .child(fileName);

        storageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String downloadUrl = uri.toString();
                        sendMessage("IMAGE", downloadUrl, 0, 0);
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Falha no upload da imagem.", Toast.LENGTH_SHORT).show();
                    Log.w("STORAGE", "Erro no upload", e);
                });
    }

    // --- Funções de Chat ---

    private void sendMessage(String type, String text, double latitude, double longitude) {
        Message message;
        if (type.equals("LOCATION")) {
            message = new Message(currentUserId, type, latitude, longitude);
        } else {
            message = new Message(text, currentUserId, type);
        }

        db.collection("chats").document(chatRoomId)
                .collection("messages")
                .add(message)
                .addOnSuccessListener(documentReference -> {
                    messageEditText.setText("");
                    if (type.equals("TEXT")) {
                        updateChatRoom(text);
                    } else if (type.equals("IMAGE")) {
                        updateChatRoom("Enviou uma foto");
                    } else if (type.equals("LOCATION")) {
                        updateChatRoom("Compartilhou a localização");
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Erro ao enviar mensagem.", Toast.LENGTH_SHORT).show());
    }

    private void updateChatRoom(String lastMessageText) {
        DocumentReference chatRoomRef = db.collection("chat_rooms").document(chatRoomId);
        String otherUserCountField = "unreadCounts." + providerId;

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("lastMessage", lastMessageText);
        updateData.put("timestamp", FieldValue.serverTimestamp());
        updateData.put(otherUserCountField, FieldValue.increment(1L));

        chatRoomRef.update(updateData)
                .addOnFailureListener(e -> Log.w("CHAT", "Falha ao atualizar a sala de chat", e));
    }

    private void clearMyUnreadCount() {
        if (chatRoomId == null || currentUserId == null) return;
        DocumentReference chatRoomRef = db.collection("chat_rooms").document(chatRoomId);
        String myCountField = "unreadCounts." + currentUserId;
        Map<String, Object> update = new HashMap<>();
        update.put(myCountField, 0L);
        chatRoomRef.update(update).addOnFailureListener(e -> Log.w("CHAT", "Falha ao zerar contador", e));
    }

    private void setupRecyclerView() {
        messageList = new ArrayList<>();
        chatAdapter = new ChatAdapter(this, messageList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        chatRecyclerView.setLayoutManager(layoutManager);
        chatRecyclerView.setAdapter(chatAdapter);
    }

    // --- CORREÇÃO DO ERRO DA SUA IMAGEM ---
    private String createChatRoomId(String userId1, String userId2) {
        if (userId1.compareTo(userId2) > 0) {
            return userId1 + "_" + userId2;
        } else {
            return userId2 + "_" + userId1;
        }
    }
    // --- FIM DA CORREÇÃO ---

    private void listenForMessages() {
        Query messagesRef = db.collection("chats").document(chatRoomId)
                .collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING);

        messagesRef.addSnapshotListener((queryDocumentSnapshots, e) -> {
            if (e != null) { Log.w("CHAT", "Listen failed.", e); return; }

            messageList.clear();
            if (queryDocumentSnapshots != null) {
                for (Message message : queryDocumentSnapshots.toObjects(Message.class)) {
                    messageList.add(message);
                }
            }
            chatAdapter.updateMessages(messageList);
            chatRecyclerView.scrollToPosition(messageList.size() - 1);
        });
    }

    private void goToLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}