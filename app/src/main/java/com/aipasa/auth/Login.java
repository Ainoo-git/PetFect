package com.aipasa.auth;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.aipasa.MainBab;
import com.aipasa.R;
import com.aipasa.configuracion.PoliticaPrivacidadActivity;
import com.aipasa.configuracion.TerminosCondicionesActivity;
import com.aipasa.main.PreferenciasActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes;
import com.google.android.gms.common.SignInButton;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.Objects;

public class Login extends AppCompatActivity {

    private TextInputEditText etUser;
    private TextInputEditText etPass;

    private FirebaseAuth mAuth;
    private GoogleSignInClient googleSignInClient;

    private SignInButton btnGoogle;
    private Button btnLogin;
    private Button btnSignup;

    private static final String PREFS = "petfect_prefs";
    private static final String PREF_PREFERENCIAS_CONFIGURADAS = "preferencias_configuradas";
    private static final String PREF_TERMINOS_ACEPTADOS = "terminos_aceptados";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUser = findViewById(R.id.etUser);
        etPass = findViewById(R.id.etPass);
        btnGoogle = findViewById(R.id.btnGoogle);
        btnLogin = findViewById(R.id.login);
        btnSignup = findViewById(R.id.signup);

        mAuth = FirebaseAuth.getInstance();

        if (!terminosAceptados()) {
            mostrarDialogTerminos();
        }

        if (mAuth.getCurrentUser() != null && terminosAceptados()) {
            abrirPantallaDespuesDeLogin();
            return;
        }

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        googleSignInClient = GoogleSignIn.getClient(this, gso);

        if (btnGoogle != null) {
            btnGoogle.setOnClickListener(v -> {
                if (!checkTerminosOrShowDialog()) {
                    return;
                }
                setGoogleSignInLoading(true);
                Intent signInIntent = googleSignInClient.getSignInIntent();
                googleSignInLauncher.launch(signInIntent);
            });
        }

        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> SignLogin(v));
        }

        if (btnSignup != null) {
            btnSignup.setOnClickListener(v -> OpenSignup(v));
        }
    }

    public void SignLogin(View view) {
        if (!checkTerminosOrShowDialog()) {
            return;
        }

        String email = Objects.requireNonNull(etUser.getText()).toString().trim();
        String password = Objects.requireNonNull(etPass.getText()).toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, getString(R.string.completa_todos_los_campos), Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etUser.setError(getString(R.string.error_email));
            return;
        }

        setEmailLoginLoading(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    setEmailLoginLoading(false);

                    if (task.isSuccessful()) {
                        Toast.makeText(
                                this,
                                getString(R.string.inicio_sesion_correcto),
                                Toast.LENGTH_SHORT
                        ).show();
                        abrirPantallaDespuesDeLogin();
                    } else {
                        String errorMsg = getString(R.string.error_autenticacion);
                        if (task.getException() != null) {
                            errorMsg = task.getException().getMessage();
                        }
                        Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    public void OpenSignup(View view) {
        if (!checkTerminosOrShowDialog()) {
            return;
        }
        startActivity(new Intent(this, SignUp.class));
    }

    private void abrirPantallaDespuesDeLogin() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean preferenciasConfiguradas =
                prefs.getBoolean(PREF_PREFERENCIAS_CONFIGURADAS, false);

        Intent intent;
        if (preferenciasConfiguradas) {
            intent = new Intent(this, MainBab.class);
        } else {
            intent = new Intent(this, PreferenciasActivity.class);
        }

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean terminosAceptados() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        return prefs.getBoolean(PREF_TERMINOS_ACEPTADOS, false);
    }

    private void guardarTerminosAceptados() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        prefs.edit().putBoolean(PREF_TERMINOS_ACEPTADOS, true).apply();
    }

    private boolean checkTerminosOrShowDialog() {
        if (!terminosAceptados()) {
            mostrarDialogTerminos();
            return false;
        }
        return true;
    }

    private void mostrarDialogTerminos() {
        Dialog dialog = new Dialog(this);

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_terms);
        dialog.setCancelable(false);

        Window window = dialog.getWindow();

        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextView tvTerminos = dialog.findViewById(R.id.tvTerminos);
        TextView tvPrivacidad = dialog.findViewById(R.id.tvPrivacidad);
        CheckBox checkAccept = dialog.findViewById(R.id.checkAccept);
        Button btnCancel = dialog.findViewById(R.id.btnCancel);
        Button btnAccept = dialog.findViewById(R.id.btnAccept);

        if (tvTerminos != null) {
            tvTerminos.setOnClickListener(v -> {
                Intent intent = new Intent(Login.this, TerminosCondicionesActivity.class);
                startActivity(intent);
            });
        }

        if (tvPrivacidad != null) {
            tvPrivacidad.setOnClickListener(v -> {
                Intent intent = new Intent(Login.this, PoliticaPrivacidadActivity.class);
                startActivity(intent);
            });
        }

        if (btnAccept != null) {
            btnAccept.setEnabled(false);
            btnAccept.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(this, R.color.gris))
            );
        }

        if (checkAccept != null && btnAccept != null) {
            checkAccept.setOnCheckedChangeListener((buttonView, isChecked) -> {
                btnAccept.setEnabled(isChecked);

                if (isChecked) {
                    checkAccept.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                    btnAccept.setBackgroundTintList(
                            ColorStateList.valueOf(ContextCompat.getColor(this, R.color.cian_botones))
                    );
                } else {
                    btnAccept.setBackgroundTintList(
                            ColorStateList.valueOf(ContextCompat.getColor(this, R.color.gris))
                    );
                }
            });
        }

        if (btnCancel != null) {
            btnCancel.setOnClickListener(v -> {
                dialog.dismiss();
                finish();
            });
        }

        if (btnAccept != null) {
            btnAccept.setOnClickListener(v -> {
                if (checkAccept != null && !checkAccept.isChecked()) {
                    checkAccept.setTextColor(ContextCompat.getColor(this, R.color.coral_alertasimp_errores));

                    Toast.makeText(
                            this,
                            getString(R.string.debes_aceptar_terminos),
                            Toast.LENGTH_SHORT
                    ).show();
                    return;
                }

                guardarTerminosAceptados();
                dialog.dismiss();

                if (mAuth.getCurrentUser() != null) {
                    abrirPantallaDespuesDeLogin();
                }
            });
        }

        dialog.show();

        Window shownWindow = dialog.getWindow();

        if (shownWindow != null) {
            shownWindow.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
            );
        }
    }

    // ActivityResultLauncher for Google Sign-In (replaces deprecated onActivityResult)
    private final androidx.activity.result.ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        setGoogleSignInLoading(false);
                        if (result.getResultCode() == RESULT_OK) {
                            Task<GoogleSignInAccount> task =
                                    GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                            try {
                                GoogleSignInAccount account = task.getResult(ApiException.class);
                                if (account != null && account.getIdToken() != null) {
                                    firebaseAuthWithGoogle(account.getIdToken());
                                } else {
                                    Toast.makeText(
                                            this,
                                            getString(R.string.error_google_sign_in),
                                            Toast.LENGTH_SHORT
                                    ).show();
                                }
                            } catch (ApiException e) {
                                handleGoogleSignInError(e);
                            }
                        } else {
                            Toast.makeText(
                                    this,
                                    getString(R.string.error_google_sign_in),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );

    private void handleGoogleSignInError(ApiException e) {
        String mensaje;
        switch (e.getStatusCode()) {
            case GoogleSignInStatusCodes.SIGN_IN_CANCELLED:
                mensaje = "Inicio de sesión cancelado";
                break;
            case GoogleSignInStatusCodes.NETWORK_ERROR:
                mensaje = "Error de red. Intenta de nuevo";
                break;
            case GoogleSignInStatusCodes.DEVELOPER_ERROR:
                mensaje = "Error de configuración. Contacta soporte";
                Log.e("Login", "Google Sign-In config error", e);
                break;
            case GoogleSignInStatusCodes.INTERNAL_ERROR:
                mensaje = "Error interno. Intenta más tarde";
                break;
            default:
                mensaje = getString(R.string.error_google_sign_in) + ": " + e.getMessage();
        }
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential =
                GoogleAuthProvider.getCredential(idToken, null);

        setGoogleSignInLoading(true);

        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    setGoogleSignInLoading(false);

                    if (task.isSuccessful()) {
                        abrirPantallaDespuesDeLogin();
                    } else {
                        Exception exception = task.getException();
                        if (exception instanceof FirebaseAuthUserCollisionException) {
                            Toast.makeText(
                                    this,
                                    "Esta cuenta ya existe con otro método de acceso. Inicia sesión con email.",
                                    Toast.LENGTH_LONG
                            ).show();
                        } else {
                            Toast.makeText(
                                    this,
                                    getString(R.string.error_autenticando_google),
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
                });
    }

    private void setGoogleSignInLoading(boolean loading) {
        if (btnGoogle != null) {
            btnGoogle.setEnabled(!loading);
        }
        if (btnLogin != null) {
            btnLogin.setEnabled(!loading);
        }
        if (btnSignup != null) {
            btnSignup.setEnabled(!loading);
        }
    }

    private void setEmailLoginLoading(boolean loading) {
        if (btnLogin != null) {
            btnLogin.setEnabled(!loading);
            btnLogin.setText(loading ? getString(R.string.cargando) : getString(R.string.login));
        }
        if (btnGoogle != null) {
            btnGoogle.setEnabled(!loading);
        }
        if (btnSignup != null) {
            btnSignup.setEnabled(!loading);
        }
    }
}