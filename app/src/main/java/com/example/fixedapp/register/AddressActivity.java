package com.example.fixedapp.register;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.fixedapp.MainActivity;
import com.example.fixedapp.R;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AddressActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private EditText addressEditText, cepEditText, complementEditText, numberEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_address);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        Intent intent = getIntent();
        String name = intent.getStringExtra("NOME");
        String email = intent.getStringExtra("EMAIL");
        String phone = intent.getStringExtra("TELEFONE");
        String cpf = intent.getStringExtra("CPF");
        String password = intent.getStringExtra("SENHA");

        addressEditText = findViewById(R.id.addressEditText);
        cepEditText = findViewById(R.id.cepEditText);
        complementEditText = findViewById(R.id.complementEditText);
        numberEditText = findViewById(R.id.numberEditText);
        ImageView backButton = findViewById(R.id.backButton);
        Button createButton = findViewById(R.id.createButton);

        backButton.setOnClickListener(v -> finish());

        createButton.setOnClickListener(v -> {
            String address = addressEditText.getText().toString().trim();
            String cep = cepEditText.getText().toString().trim();
            String complement = complementEditText.getText().toString().trim();
            String number = numberEditText.getText().toString().trim();

            if (!validateAddress(address, cep, number)) {
                return; // Para se a validação do endereço falhar
            }

            if (email == null || password == null) {
                Toast.makeText(AddressActivity.this, "Erro: dados de login não encontrados. Tente novamente.", Toast.LENGTH_LONG).show();
                return;
            }

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            String userId = mAuth.getCurrentUser().getUid();
                            saveUserData(userId, name, email, phone, cpf, address, cep, complement, number);
                        } else {
                            handleAuthFailure(task);
                        }
                    });
        });
    }

    private boolean validateAddress(String address, String cep, String number) {
        if (address.isEmpty()) {
            addressEditText.setError("Endereço é obrigatório.");
            addressEditText.requestFocus();
            return false;
        }

        if (cep.length() != 8) {
            cepEditText.setError("CEP deve ter 8 dígitos.");
            cepEditText.requestFocus();
            return false;
        }

        if (number.isEmpty()) {
            numberEditText.setError("Número é obrigatório.");
            numberEditText.requestFocus();
            return false;
        }
        return true;
    }

    private void saveUserData(String userId, String name, String email, String phone, String cpf,
                              String address, String cep, String complement, String number) {
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("phone", phone);
        user.put("cpf", cpf);
        user.put("address", address);
        user.put("cep", cep);
        user.put("complement", complement);
        user.put("number", number);

        db.collection("users").document(userId).set(user)
                .addOnSuccessListener(aVoid -> {
                    Log.d("FIRESTORE", "Dados do usuário salvos com sucesso!");
                    Toast.makeText(AddressActivity.this, "Cadastro realizado com sucesso!", Toast.LENGTH_LONG).show();

                    Intent loginIntent = new Intent(AddressActivity.this, MainActivity.class);
                    loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(loginIntent);
                    finishAffinity();
                })
                .addOnFailureListener(e -> {
                    Log.w("FIRESTORE", "Erro ao salvar dados do usuário", e);
                    Toast.makeText(AddressActivity.this, "Falha ao salvar dados. Tente novamente.", Toast.LENGTH_LONG).show();
                });
    }

    private void handleAuthFailure(@NonNull Task<AuthResult> task) {
        Log.w("FIREBASE_AUTH", "createUserWithEmail:failure", task.getException());
        String errorMessage = "Ocorreu um erro no cadastro.";
        try {
            throw task.getException();
        } catch (FirebaseAuthUserCollisionException e) {
            errorMessage = "Este e-mail já está em uso por outra conta.";
        } catch (FirebaseAuthWeakPasswordException e) {
            errorMessage = "A senha é muito fraca.";
        } catch (Exception e) {
            if (e.getMessage() != null) { errorMessage = e.getMessage(); }
        }
        Toast.makeText(AddressActivity.this, "Falha no cadastro: " + errorMessage, Toast.LENGTH_LONG).show();
    }
}