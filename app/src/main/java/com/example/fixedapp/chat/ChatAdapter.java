package com.example.fixedapp.chat;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.fixedapp.chat.chatimage.FullImageActivity;
import com.example.fixedapp.HomeActivity;
import com.example.fixedapp.R;
import com.google.firebase.auth.FirebaseAuth;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

    private static final int VIEW_TYPE_SENT = 1;
    private static final int VIEW_TYPE_RECEIVED = 2;

    private Context context;
    private List<Message> messageList;
    private String currentUserId;

    public ChatAdapter(Context context, List<Message> messageList) {
        this.context = context;
        this.messageList = messageList;
        this.currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    @Override
    public int getItemViewType(int position) {
        Message message = messageList.get(position);
        if (message.getSenderId() != null && message.getSenderId().equals(currentUserId)) {
            return VIEW_TYPE_SENT;
        } else {
            return VIEW_TYPE_RECEIVED;
        }
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        if (viewType == VIEW_TYPE_SENT) {
            view = LayoutInflater.from(context).inflate(R.layout.item_chat_message_sent, parent, false);
        } else {
            view = LayoutInflater.from(context).inflate(R.layout.item_chat_message_received, parent, false);
        }
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messageList.get(position);

        String type = message.getType() != null ? message.getType() : "TEXT";

        // Esconde todos os balões primeiro
        holder.tvMessage.setVisibility(View.GONE);
        holder.imageCard.setVisibility(View.GONE);
        holder.locationCard.setVisibility(View.GONE);

        switch (type) {
            case "TEXT":
                // Mostra o balão de TEXTO
                holder.tvMessage.setVisibility(View.VISIBLE);
                holder.tvMessage.setText(message.getText());
                break;

            case "IMAGE":
                // Mostra o balão de IMAGEM
                holder.imageCard.setVisibility(View.VISIBLE);
                Glide.with(context)
                        .load(message.getText()) // A URL da imagem está no campo 'text'
                        .placeholder(R.drawable.ic_profile) // Um placeholder
                        .into(holder.ivMessageImage);

                // --- MUDANÇA AQUI: ADICIONA O CLIQUE ---
                holder.imageCard.setOnClickListener(v -> {
                    Intent intent = new Intent(context, FullImageActivity.class);
                    intent.putExtra("IMAGE_URL", message.getText());
                    context.startActivity(intent);
                });
                break;

            case "LOCATION":
                // Mostra o balão de LOCALIZAÇÃO
                holder.locationCard.setVisibility(View.VISIBLE);
                holder.tvLocationMessage.setText(message.getText());

                holder.locationCard.setOnClickListener(v -> {
                    // 1. Cria um Intent para ABRIR A HOME ACTIVITY
                    Intent intent = new Intent(context, HomeActivity.class);

                    // 2. Adiciona as coordenadas como "Extras"
                    intent.putExtra("TARGET_LATITUDE", message.getLatitude());
                    intent.putExtra("TARGET_LONGITUDE", message.getLongitude());

                    // 3. Adiciona as "Flags" para trazer a Home para frente
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

                    context.startActivity(intent);
                });
                break;
        }
    }

    @Override
    public int getItemCount() {
        return messageList.size();
    }

    public void updateMessages(List<Message> newMessages) {
        this.messageList = newMessages;
        notifyDataSetChanged();
    }


    public static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;
        CardView imageCard;
        ImageView ivMessageImage;
        CardView locationCard;
        TextView tvLocationMessage;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            imageCard = itemView.findViewById(R.id.imageCard);
            ivMessageImage = itemView.findViewById(R.id.ivMessageImage);
            locationCard = itemView.findViewById(R.id.locationCard);
            tvLocationMessage = itemView.findViewById(R.id.tvLocationMessage);
        }
    }
}