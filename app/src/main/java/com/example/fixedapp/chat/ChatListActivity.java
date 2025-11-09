package com.example.fixedapp.chat;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.fixedapp.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ChatListActivity extends AppCompatActivity {

    private ImageView backButton;
    private RecyclerView chatListRecyclerView;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ChatListAdapter chatListAdapter;
    private List<ChatRoom> chatRoomList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_list);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        backButton = findViewById(R.id.backButton);
        chatListRecyclerView = findViewById(R.id.chatListRecyclerView);

        backButton.setOnClickListener(v -> finish());

        setupRecyclerView();
        listenForChatRooms();
    }

    private void setupRecyclerView() {
        chatRoomList = new ArrayList<>();
        chatListAdapter = new ChatListAdapter(chatRoomList, this);
        chatListRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatListRecyclerView.setAdapter(chatListAdapter);
    }

    // Função que "ouve" a lista de chats em tempo real
    private void listenForChatRooms() {
        String currentUserId = mAuth.getUid();
        if (currentUserId == null) return;

        Query query = db.collection("chat_rooms")
                .whereArrayContains("participantIds", currentUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING);

        query.addSnapshotListener((value, error) -> {
            if (error != null) {
                // ** IMPORTANTE: ERRO DE ÍNDICE PROVAVELMENTE ACONTECERÁ AQUI **
                Log.w("FIRESTORE", "Erro ao ouvir lista de chats.", error);
                Toast.makeText(this, "Erro ao carregar chats. (Verifique o Logcat pelo link do índice)", Toast.LENGTH_LONG).show();
                return;
            }

            chatRoomList.clear();
            if (value != null) {
                for (QueryDocumentSnapshot doc : value) {
                    ChatRoom room = doc.toObject(ChatRoom.class);
                    room.setChatRoomId(doc.getId()); // Guarda o ID do documento
                    chatRoomList.add(room);
                }
            }
            chatListAdapter.updateChatRooms(chatRoomList);
        });
    }
}