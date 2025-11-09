package com.example.fixedapp.profile;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.fixedapp.MainActivity;
import com.example.fixedapp.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class ProfileActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private TextView tvName;
    // 1. Variável 'chatsButton' FOI REMOVIDA DAQUI
    private Button changePasswordButton, logoutButton;
    private ImageView profileImageView;
    private FloatingActionButton editProfileButton;

    private Uri imageUri;

    // --- Lançadores de Permissão e Galeria (Sem alteração) ---
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openGallery();
                } else {
                    Toast.makeText(this, "Permissão para acessar a galeria foi negada.", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imageUri = uri;
                    // Usa o Glide para o preview imediato e com corte circular
                    Glide.with(this).load(imageUri).circleCrop().into(profileImageView);
                    uploadImageToStorage();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        tvName = findViewById(R.id.tvProfileName);
        profileImageView = findViewById(R.id.profileImageView);
        editProfileButton = findViewById(R.id.editProfileButton);
        changePasswordButton = findViewById(R.id.changePasswordButton);
        logoutButton = findViewById(R.id.logoutButton);
        ImageView backButton = findViewById(R.id.backButton);

        // 2. A linha 'chatsButton = findViewById(...)' FOI REMOVIDA

        backButton.setOnClickListener(v -> finish());
        editProfileButton.setOnClickListener(v -> requestStoragePermission());
        changePasswordButton.setOnClickListener(v -> showPasswordConfirmationDialog());

        // 3. O listener do 'chatsButton' FOI REMOVIDO

        logoutButton.setOnClickListener(v -> showLogoutConfirmationDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadUserProfile();
    }

    private void requestStoragePermission() {
        String permission;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permission = Manifest.permission.READ_MEDIA_IMAGES;
        } else {
            permission = Manifest.permission.READ_EXTERNAL_STORAGE;
        }

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            requestPermissionLauncher.launch(permission);
        }
    }

    private void openGallery() {
        pickImageLauncher.launch("image/*");
    }

    private void uploadImageToStorage() {
        if (imageUri == null || mAuth.getCurrentUser() == null) return;
        String userId = mAuth.getCurrentUser().getUid();
        StorageReference profileImageRef = storage.getReference()
                .child("profile_images")
                .child(userId + ".jpg");

        profileImageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    profileImageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        saveImageUrlToFirestore(imageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ProfileActivity.this, "Falha no upload da imagem.", Toast.LENGTH_SHORT).show();
                    Log.w("STORAGE", "Erro ao fazer upload", e);
                });
    }

    private void saveImageUrlToFirestore(String imageUrl) {
        String userId = mAuth.getCurrentUser().getUid();
        DocumentReference userDocRef = db.collection("users").document(userId);

        userDocRef.update("profileImageUrl", imageUrl)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(ProfileActivity.this, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ProfileActivity.this, "Erro ao salvar o link da foto.", Toast.LENGTH_SHORT).show();
                });
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }

        String userId = currentUser.getUid();
        DocumentReference userDocRef = db.collection("users").document(userId);

        userDocRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                DocumentSnapshot document = task.getResult();
                if (document.exists()) {
                    tvName.setText(document.getString("name"));
                    String imageUrl = document.getString("profileImageUrl");

                    if (imageUrl != null && !imageUrl.isEmpty()) {
                        Glide.with(this)
                                .load(imageUrl)
                                .circleCrop()
                                .placeholder(R.drawable.ic_profile)
                                .error(R.drawable.ic_profile)
                                .into(profileImageView);
                    } else {
                        Glide.with(this)
                                .load(R.drawable.ic_profile)
                                .circleCrop()
                                .into(profileImageView);
                    }
                } else {
                    Toast.makeText(this, "Dados do perfil não encontrados.", Toast.LENGTH_SHORT).show();
                }
            } else {
                Log.w("FIRESTORE", "Erro ao buscar documento.", task.getException());
            }
        });
    }

    private void showPasswordConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmar Alteração de Senha")
                .setMessage("Um e-mail para redefinição de senha será enviado. Deseja continuar?")
                .setPositiveButton("Sim, enviar", (dialog, which) -> sendPasswordResetEmail())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void sendPasswordResetEmail() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null && user.getEmail() != null) {
            mAuth.sendPasswordResetEmail(user.getEmail())
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(ProfileActivity.this, "Link enviado para seu e-mail.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(ProfileActivity.this, "Falha ao enviar e-mail.", Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void showLogoutConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmar Saída")
                .setMessage("Deseja realmente sair do aplicativo?")
                .setPositiveButton("Sair", (dialog, which) -> logout())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void logout() {
        mAuth.signOut();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}