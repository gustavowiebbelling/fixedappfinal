package com.example.fixedapp.register;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;

import com.example.fixedapp.R;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        ImageView backButton = findViewById(R.id.backButton);
        Button nextButton = findViewById(R.id.nextButton);
        EditText nameEditText = findViewById(R.id.nameEditText);
        EditText emailEditText = findViewById(R.id.emailEditText);
        EditText phoneEditText = findViewById(R.id.phoneEditText);
        EditText cpfEditText = findViewById(R.id.cpfEditText);
        EditText passwordEditText = findViewById(R.id.passwordEditText);
        EditText confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);

        backButton.setOnClickListener(v -> finish());

        nextButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString().trim();
            String email = emailEditText.getText().toString().trim();
            String phone = phoneEditText.getText().toString().trim();
            String cpf = cpfEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();
            String confirmPassword = confirmPasswordEditText.getText().toString().trim();

            if (!validateInputs(name, email, phone, cpf, password, confirmPassword, nameEditText, emailEditText, phoneEditText, cpfEditText, passwordEditText, confirmPasswordEditText)) {
                return; // Se a validação falhar, para aqui.
            }

            Intent intent = new Intent(RegisterActivity.this, AddressActivity.class);
            intent.putExtra("NOME", name);
            intent.putExtra("EMAIL", email);
            intent.putExtra("TELEFONE", phone);
            intent.putExtra("CPF", cpf);
            intent.putExtra("SENHA", password);
            startActivity(intent);
        });
    }

    private boolean validateInputs(String name, String email, String phone, String cpf, String password, String confirm,
                                   EditText nameET, EditText emailET, EditText phoneET, EditText cpfET, EditText passwordET, EditText confirmET) {

        if (name.isEmpty()) {
            nameET.setError("Nome é obrigatório.");
            nameET.requestFocus();
            return false;
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailET.setError("Insira um e-mail válido.");
            emailET.requestFocus();
            return false;
        }

        if (phone.length() < 9 || phone.length() > 11) {
            phoneET.setError("Telefone deve ter entre 9 e 11 dígitos.");
            phoneET.requestFocus();
            return false;
        }

        if (cpf.length() != 11) {
            cpfET.setError("CPF deve ter 11 dígitos.");
            cpfET.requestFocus();
            return false;
        }

        // --- VALIDAÇÃO DE SENHA FORTE ---
        if (password.length() < 8) {
            passwordET.setError("A senha deve ter no mínimo 8 caracteres.");
            passwordET.requestFocus();
            return false;
        }
        if (!password.matches(".*[A-Z].*")) {
            passwordET.setError("A senha deve conter pelo menos uma letra maiúscula.");
            passwordET.requestFocus();
            return false;
        }
        if (!password.matches(".*[a-z].*")) {
            passwordET.setError("A senha deve conter pelo menos uma letra minúscula.");
            passwordET.requestFocus();
            return false;
        }
        if (!password.matches(".*[0-9].*")) {
            passwordET.setError("A senha deve conter pelo menos um número.");
            passwordET.requestFocus();
            return false;
        }
        if (!password.matches(".*[@#$%^&+=!].*")) {
            passwordET.setError("A senha deve conter um caractere especial (@#$%^&+=!).");
            passwordET.requestFocus();
            return false;
        }

        if (!password.equals(confirm)) {
            confirmET.setError("As senhas não são iguais.");
            confirmET.requestFocus();
            return false;
        }

        return true; // Todos os campos são válidos
    }
}