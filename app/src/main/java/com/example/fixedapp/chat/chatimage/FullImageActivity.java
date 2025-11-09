package com.example.fixedapp.chat.chatimage;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.fixedapp.R;
import com.github.chrisbanes.photoview.PhotoView;

public class FullImageActivity extends AppCompatActivity {

    private PhotoView photoView;
    private ImageView ivBackButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Deixa a atividade em tela cheia (esconde a barra de status)
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_full_image);

        photoView = findViewById(R.id.photo_view);
        ivBackButton = findViewById(R.id.iv_back_button);

        // Pega a URL da imagem que o ChatAdapter enviou
        String imageUrl = getIntent().getStringExtra("IMAGE_URL");

        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this)
                    .load(imageUrl)
                    .into(photoView);
        } else {
            // Se der erro, só fecha a tela
            Toast.makeText(this, "Erro ao carregar imagem", Toast.LENGTH_SHORT).show();
            finish();
        }

        // Define a ação de fechar a tela
        ivBackButton.setOnClickListener(v -> {
            finish(); // Simplesmente fecha esta atividade
        });
    }
}