package com.example.fixedapp.chat;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.fixedapp.R;
import com.google.firebase.auth.FirebaseAuth;
import java.util.List;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    private List<ChatRoom> chatRoomList;
    private Context context;
    private String currentUserId;

    public ChatListAdapter(List<ChatRoom> chatRoomList, Context context) {
        this.chatRoomList = chatRoomList;
        this.context = context;
        this.currentUserId = FirebaseAuth.getInstance().getUid();
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_chat_list, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatRoom chatRoom = chatRoomList.get(position);

        String otherUserId = "";
        for (String id : chatRoom.getParticipantIds()) {
            if (!id.equals(currentUserId)) {
                otherUserId = id;
                break;
            }
        }

        if (otherUserId.isEmpty()) return; // Se algo der errado, para aqui

        // Pega os dados do outro usuário
        String otherUserName = chatRoom.getParticipantNames().get(otherUserId);
        String otherUserPhoto = chatRoom.getParticipantPhotos().get(otherUserId);

        holder.tvName.setText(otherUserName != null ? otherUserName : "Usuário");
        holder.tvLastMessage.setText(chatRoom.getLastMessage());

        // Carrega a foto
        Glide.with(context)
                .load(otherUserPhoto)
                .circleCrop()
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(holder.ivProfilePic);

        // --- LÓGICA DO CONTADOR (A PARTE NOVA) ---
        if (chatRoom.getUnreadCounts() != null && chatRoom.getUnreadCounts().containsKey(currentUserId)) {
            long unreadCount = chatRoom.getUnreadCounts().get(currentUserId);

            if (unreadCount > 0) {
                holder.tvUnreadCount.setText(String.valueOf(unreadCount));
                holder.tvUnreadCount.setVisibility(View.VISIBLE);
            } else {
                // Se for 0, esconde o contador
                holder.tvUnreadCount.setVisibility(View.GONE);
            }
        } else {
            // Se não houver mapa de contagem, esconde
            holder.tvUnreadCount.setVisibility(View.GONE);
        }

        // Define o clique no item (sem mudança)
        String finalOtherUserId = otherUserId;
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ChatActivity.class);
            intent.putExtra("PROVIDER_ID", finalOtherUserId);
            intent.putExtra("PROVIDER_NAME", otherUserName);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return chatRoomList.size();
    }

    public void updateChatRooms(List<ChatRoom> newChatRooms) {
        this.chatRoomList = newChatRooms;
        notifyDataSetChanged();
    }

    // --- ViewHolder ATUALIZADO ---
    public static class ChatViewHolder extends RecyclerView.ViewHolder {
        ImageView ivProfilePic;
        TextView tvName, tvLastMessage;
        TextView tvUnreadCount; // O novo contador

        public ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            ivProfilePic = itemView.findViewById(R.id.ivChatListProfilePic);
            tvName = itemView.findViewById(R.id.tvChatListName);
            tvLastMessage = itemView.findViewById(R.id.tvChatListLastMessage);
            tvUnreadCount = itemView.findViewById(R.id.tvUnreadCount); // Conecta o contador
        }
    }
}