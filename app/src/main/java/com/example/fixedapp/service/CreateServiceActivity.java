package com.example.fixedapp.service;

import androidx.appcompat.app.AlertDialog; // Importe o AlertDialog
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.fixedapp.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList; // Importe o ArrayList
import java.util.HashMap;
import java.util.Map;

public class CreateServiceActivity extends AppCompatActivity {

    private ImageView backButton;
    private TextView serviceTypeSelector; // O TextView que abre o pop-up
    private EditText descriptionEditText;
    private EditText titleEditText; // O novo campo de Título
    private Button createButton;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private String providerName = "";
    private String[] serviceTypes; // A lista de serviços do strings.xml
    private boolean[] selectedServiceTypes; // Array para controlar quais estão marcados
    private ArrayList<String> selectedServicesList = new ArrayList<>(); // Lista final de selecionados

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_service);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Conectando os componentes do XML
        backButton = findViewById(R.id.backButton);
        serviceTypeSelector = findViewById(R.id.serviceTypeSelector); // O TextView clicável
        descriptionEditText = findViewById(R.id.descriptionEditText);
        titleEditText = findViewById(R.id.titleEditText); // O novo campo de Título
        createButton = findViewById(R.id.createButton);

        backButton.setOnClickListener(v -> finish());

        // --- Configura o Seletor de Múltipla Escolha ---
        serviceTypes = getResources().getStringArray(R.array.service_types);
        selectedServiceTypes = new boolean[serviceTypes.length]; // Todos começam desmarcados

        // Define o clique no TextView para abrir o pop-up
        serviceTypeSelector.setOnClickListener(v -> showServiceTypeDialog());

        // Busca o nome do prestador para salvar junto com o serviço
        fetchProviderName();

        // Define o clique do botão Criar
        createButton.setOnClickListener(v -> {
            String title = titleEditText.getText().toString().trim(); // Pega o Título
            String description = descriptionEditText.getText().toString().trim();

            // Valida os novos campos
            if (validateInputs(title, description)) {
                saveServiceToFirestore(title, selectedServicesList, description);
            }
        });
    }

    // Função que cria e mostra o Pop-up de seleção múltipla
    private void showServiceTypeDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Selecione os Tipos de Serviço");
        builder.setCancelable(false); // Impede de fechar clicando fora

        builder.setMultiChoiceItems(serviceTypes, selectedServiceTypes, (dialog, which, isChecked) -> {
            // Atualiza o array de booleanos quando um item é clicado
            selectedServiceTypes[which] = isChecked;
        });

        // Botão "OK"
        builder.setPositiveButton("OK", (dialog, which) -> {
            selectedServicesList.clear(); // Limpa a lista antiga
            StringBuilder stringBuilder = new StringBuilder();

            // Constrói a string para mostrar no TextView
            for (int i = 0; i < selectedServiceTypes.length; i++) {
                if (selectedServiceTypes[i]) {
                    selectedServicesList.add(serviceTypes[i]); // Adiciona na lista final
                    stringBuilder.append(serviceTypes[i]).append(", ");
                }
            }

            // Remove a última vírgula e espaço
            if (stringBuilder.length() > 2) {
                stringBuilder.setLength(stringBuilder.length() - 2);
            }

            if (stringBuilder.length() == 0) {
                serviceTypeSelector.setText("Clique para selecionar os tipos");
            } else {
                serviceTypeSelector.setText(stringBuilder.toString());
            }
        });

        // Botão "Cancelar"
        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    // Busca o nome do usuário logado no Firestore
    private void fetchProviderName() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String userId = user.getUid();
            DocumentReference userDoc = db.collection("users").document(userId);
            userDoc.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    providerName = documentSnapshot.getString("name");
                }
            });
        }
    }

    // Valida os campos antes de salvar
    private boolean validateInputs(String title, String description) {
        if (title.isEmpty()) {
            titleEditText.setError("O título é obrigatório.");
            titleEditText.requestFocus();
            return false;
        }
        if (selectedServicesList.isEmpty()) {
            Toast.makeText(this, "Selecione pelo menos um tipo de serviço.", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (description.isEmpty()) {
            descriptionEditText.setError("A descrição é obrigatória.");
            descriptionEditText.requestFocus();
            return false;
        }
        return true;
    }

    // Salva o novo serviço no Firestore
    private void saveServiceToFirestore(String title, ArrayList<String> serviceTypesList, String description) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Erro: Nenhum usuário logado.", Toast.LENGTH_SHORT).show();
            return;
        }
        String userId = user.getUid();

        Map<String, Object> service = new HashMap<>();
        service.put("title", title); // Salva o Título
        service.put("providerId", userId);
        service.put("providerName", providerName);
        service.put("serviceTypes", serviceTypesList); // Salva a LISTA de serviços
        service.put("description", description);
        service.put("rating", 0.0); // Nota inicial (vamos mudar isso depois)
        service.put("totalRatings", 0);
        service.put("timestamp", System.currentTimeMillis());

        db.collection("services")
                .add(service) // .add() cria um ID aleatório para o *serviço*
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(CreateServiceActivity.this, "Serviço criado com sucesso!", Toast.LENGTH_SHORT).show();

                    // NAVEGAÇÃO: Vai para a lista de serviços (como você pediu)
                    Intent intent = new Intent(CreateServiceActivity.this, ServiceListActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish(); // Fecha esta tela
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(CreateServiceActivity.this, "Erro ao criar serviço.", Toast.LENGTH_SHORT).show();
                    Log.w("FIRESTORE", "Error adding document", e);
                });
    }
}