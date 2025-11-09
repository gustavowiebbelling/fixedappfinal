package com.example.fixedapp.register;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import com.example.fixedapp.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;

public class ForgotPasswordActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private EditText emailEditText;
    private Button sendButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        // Inicializa o Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Encontra os componentes da tela
        emailEditText = findViewById(R.id.emailEditText);
        sendButton = findViewById(R.id.sendButton); // O nome do botão foi atualizado no XML
        ImageView backButton = findViewById(R.id.backButton);

        // --- Lógica do Botão Voltar ---
        backButton.setOnClickListener(v -> finish());

        // --- Lógica do Botão Enviar E-mail ---
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetPassword();
            }
        });
    }

    private void resetPassword() {
        String email = emailEditText.getText().toString().trim();

        // Validações
        if (email.isEmpty()) {
            emailEditText.setError("E-mail é obrigatório!");
            emailEditText.requestFocus();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Por favor, insira um e-mail válido!");
            emailEditText.requestFocus();
            return;
        }

        // Envia o e-mail de redefinição
        mAuth.sendPasswordResetEmail(email).addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                if (task.isSuccessful()) {
                    Toast.makeText(ForgotPasswordActivity.this, "E-mail de recuperação enviado! Verifique sua caixa de entrada.", Toast.LENGTH_LONG).show();
                    // Opcional: voltar para a tela de login
                    finish();
                } else {
                    Toast.makeText(ForgotPasswordActivity.this, "Falha ao enviar e-mail. Verifique se o e-mail está correto e tente novamente.", Toast.LENGTH_LONG).show();
                }
            }
        });
    }
}