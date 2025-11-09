package com.example.fixedapp.service;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager; // Importe isso
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.fixedapp.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query; // Importe isso
import com.google.firebase.firestore.QueryDocumentSnapshot; // Importe isso

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ServiceListActivity extends AppCompatActivity {

    private ImageView backButton;
    private AutoCompleteTextView serviceFilterDropdown;
    private RecyclerView servicesRecyclerView;

    private FirebaseFirestore db;
    private ServiceAdapter serviceAdapter;
    private List<Service> serviceList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_list);

        db = FirebaseFirestore.getInstance();
        serviceList = new ArrayList<>();

        backButton = findViewById(R.id.backButton);
        serviceFilterDropdown = findViewById(R.id.autoCompleteServiceFilter);
        servicesRecyclerView = findViewById(R.id.servicesRecyclerView);

        backButton.setOnClickListener(v -> finish());

        // 1. Configura o RecyclerView (A Lista)
        setupRecyclerView();

        // 2. Configura o Filtro (Dropdown)
        setupFilterDropdown();

        // 3. Carrega os dados do Firestore
        loadServicesFromFirestore("Todos os Serviços"); // Carrega todos por padrão
    }

    private void setupRecyclerView() {
        // Cria o adaptador com a lista vazia
        serviceAdapter = new ServiceAdapter(serviceList, this);
        // Define como os itens serão organizados (um embaixo do outro)
        servicesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        // Conecta o RecyclerView ao nosso adaptador
        servicesRecyclerView.setAdapter(serviceAdapter);
    }

    private void setupFilterDropdown() {
        List<String> serviceTypes = new ArrayList<>(Arrays.asList(getResources().getStringArray(R.array.service_types)));
        serviceTypes.add(0, "Todos os Serviços");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                serviceTypes
        );
        serviceFilterDropdown.setAdapter(adapter);

        // Define o texto inicial do filtro
        serviceFilterDropdown.setText(adapter.getItem(0), false);

        // Define o que acontece quando um item é clicado
        serviceFilterDropdown.setOnItemClickListener((parent, view, position, id) -> {
            String selectedFilter = (String) parent.getItemAtPosition(position);
            loadServicesFromFirestore(selectedFilter); // Busca no Firestore com o filtro
        });
    }

    // FUNÇÃO QUE BUSCA OS DADOS NO FIREBASE!
    private void loadServicesFromFirestore(String filter) {
        Log.d("FIRESTORE", "Buscando serviços com filtro: " + filter);

        // Limpa a lista antiga antes de carregar novos dados
        serviceList.clear();

        // Cria a "query" (pergunta) para o Firestore
        Query query;
        if (filter.equals("Todos os Serviços")) {
            // Se for "Todos", busca a coleção inteira
            query = db.collection("services").orderBy("timestamp", Query.Direction.DESCENDING);
        } else {
            // Se for um filtro (ex: "Carpintaria"), busca por ele
            query = db.collection("services")
                    .whereArrayContains("serviceTypes", filter) // Procura na lista "serviceTypes"
                    .orderBy("timestamp", Query.Direction.DESCENDING);
        }

        // Executa a busca
        query.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                if (task.getResult().isEmpty()) {
                    Toast.makeText(ServiceListActivity.this, "Nenhum serviço encontrado.", Toast.LENGTH_SHORT).show();
                }

                // Itera (passa por) cada documento encontrado
                for (QueryDocumentSnapshot document : task.getResult()) {
                    // Converte o documento do Firestore para o nosso objeto "Service"
                    Service service = document.toObject(Service.class);
                    // Guarda o ID do documento dentro do objeto (para usar no clique)
                    service.setDocumentId(document.getId());
                    serviceList.add(service);
                }
                // Avisa o adaptador que a lista foi atualizada
                serviceAdapter.updateData(serviceList);
            } else {
                Log.w("FIRESTORE", "Erro ao buscar serviços: ", task.getException());
                Toast.makeText(ServiceListActivity.this, "Erro ao carregar serviços.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}