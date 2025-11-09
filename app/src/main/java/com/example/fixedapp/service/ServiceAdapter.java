package com.example.fixedapp.service;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fixedapp.R;

import java.util.List;

public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.ServiceViewHolder> {

    private List<Service> serviceList;
    private Context context;

    public ServiceAdapter(List<Service> serviceList, Context context) {
        this.serviceList = serviceList;
        this.context = context;
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.service_list_item, parent, false);
        return new ServiceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        Service service = serviceList.get(position);

        // Preenche o Título
        holder.tvServiceTitle.setText(service.getTitle());

        // Preenche o Nome do Prestador
        holder.tvProviderName.setText("por " + service.getProviderName());

        // Preenche as Tags
        if (service.getServiceTypes() != null && !service.getServiceTypes().isEmpty()) {
            String tags = TextUtils.join(", ", service.getServiceTypes());
            holder.tvServiceTags.setText(tags);
        } else {
            holder.tvServiceTags.setText("");
        }

        // Chama a função para desenhar as estrelas
        setRatingStars(holder.starsLayout, service.getRating());

        // Define o clique no card (para a tela de detalhes)
        holder.itemView.setOnClickListener(v -> {
            // Ação: Abrir a tela de detalhes
            Intent intent = new Intent(context, ServiceDetailActivity.class);
            // Envia o ID do documento do SERVIÇO para a próxima tela
            intent.putExtra("SERVICE_ID", service.getDocumentId());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return serviceList.size();
    }

    // Função para atualizar a lista
    public void updateData(List<Service> newServiceList) {
        this.serviceList = newServiceList;
        notifyDataSetChanged(); // Avisa o RecyclerView que os dados mudaram
    }

    // --- FUNÇÃO DAS ESTRELAS (READICIONADA) ---
    private void setRatingStars(LinearLayout starsLayout, double rating) {
        starsLayout.removeAllViews(); // Limpa as estrelas do placeholder

        // Pega o tamanho da estrela do XML (converte 20dp para pixels)
        int starSize = (int) (20 * context.getResources().getDisplayMetrics().density);

        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(context);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(starSize, starSize);
            star.setLayoutParams(params);

            if (rating >= i) {
                star.setImageResource(R.drawable.ic_star_filled); // Estrela Cheia
            } else if (rating >= (i - 0.5)) {
                star.setImageResource(R.drawable.ic_star_half); // Meia Estrela
            } else {
                star.setImageResource(R.drawable.ic_star_outline); // Estrela Vazia
            }

            // Pinta a estrela de dourado
            star.setColorFilter(ContextCompat.getColor(context, R.color.gold));

            starsLayout.addView(star);
        }
    }

    // --- ViewHolder ATUALIZADO ---
    public static class ServiceViewHolder extends RecyclerView.ViewHolder {
        TextView tvServiceTitle, tvProviderName, tvServiceTags;
        LinearLayout starsLayout; // Layout das estrelas foi readicionado

        public ServiceViewHolder(@NonNull View itemView) {
            super(itemView);
            tvServiceTitle = itemView.findViewById(R.id.tvServiceTitle);
            tvProviderName = itemView.findViewById(R.id.tvProviderName);
            tvServiceTags = itemView.findViewById(R.id.tvServiceTags);
            starsLayout = itemView.findViewById(R.id.starsLayout); // Conectado ao layout
        }
    }
}