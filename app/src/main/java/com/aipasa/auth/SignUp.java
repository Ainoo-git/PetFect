package com.aipasa.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.aipasa.R;
import com.aipasa.main.PreferenciasActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class SignUp extends AppCompatActivity {

    private TextInputLayout tilUsername;
    private TextInputEditText etUsername;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnRegister;
    private Button btnGoToLogin;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        tilUsername = findViewById(R.id.tilUsername);
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnRegister = findViewById(R.id.btnRegister);
        btnGoToLogin = findViewById(R.id.btnGoToLogin);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> crearCuenta(v));
        }

        if (btnGoToLogin != null) {
            btnGoToLogin.setOnClickListener(v -> openLogin(v));
        }
    }

    public void crearCuenta(View view) {
        String username = Objects.requireNonNull(etUsername.getText()).toString().trim();
        String email = Objects.requireNonNull(etEmail.getText()).toString().trim();
        String password = Objects.requireNonNull(etPassword.getText()).toString().trim();

        boolean isValid = true;

        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.introduce_nombre_usuario));
            isValid = false;
        } else if (username.length() < 3) {
            tilUsername.setError("El nombre de usuario debe tener al menos 3 caracteres");
            isValid = false;
        } else {
            tilUsername.setError(null);
        }

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.introduce_correo));
            isValid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            isValid = false;
        } else {
            etEmail.setError(null);
        }

        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.password));
            isValid = false;
        } else if (password.length() < 6) {
            etPassword.setError(getString(R.string.password_minimo));
            isValid = false;
        } else {
            etPassword.setError(null);
        }

        if (!isValid) {
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String uid = Objects.requireNonNull(mAuth.getCurrentUser()).getUid();
                        guardarUsuarioEnFirestore(uid, username, email);
                    } else {
                        setLoading(false);
                        Exception exception = task.getException();
                        if (exception instanceof FirebaseAuthUserCollisionException) {
                            Toast.makeText(this,
                                    "Este email ya está registrado. Inicia sesión o usa otro email.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(this,
                                    getString(R.string.error_general, exception != null ? exception.getMessage() : "Error desconocido"),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void guardarUsuarioEnFirestore(String uid, String username, String email) {
        Map<String, Object> usuario = new HashMap<>();
        usuario.put("nombreUsuario", username);
        usuario.put("email", email);
        usuario.put("userId", uid);
        usuario.put("fechaCreacion", com.google.firebase.Timestamp.now());
        usuario.put("fotoPerfil", "");
        usuario.put("telefono", "");

        db.collection("usuarios").document(uid)
                .set(usuario)
                .addOnSuccessListener(aVoid -> {
                    setLoading(false);
                    Toast.makeText(this,
                            getString(R.string.cuenta_creada_correctamente),
                            Toast.LENGTH_SHORT).show();
                    startActivity(new Intent(SignUp.this, PreferenciasActivity.class));
                    finish();
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this,
                            getString(R.string.error_general, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }

    public void openLogin(View view) {
        startActivity(new Intent(this, Login.class));
        finish();
    }

    private void setLoading(boolean loading) {
        if (btnRegister != null) {
            btnRegister.setEnabled(!loading);
            btnRegister.setText(loading ? getString(R.string.publicando) : getString(R.string.create_account));
        }
        if (btnGoToLogin != null) {
            btnGoToLogin.setEnabled(!loading);
        }
        if (etUsername != null) etUsername.setEnabled(!loading);
        if (etEmail != null) etEmail.setEnabled(!loading);
        if (etPassword != null) etPassword.setEnabled(!loading);
    }
}