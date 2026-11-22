package com.jhon1.calfree;

import com.jhon1.calfree.data.Accounts;
import com.jhon1.calfree.data.Goals;


import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import org.json.JSONObject;

import java.util.concurrent.Executor;

public class LoginActivity extends Activity {

    private TextView loginError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Accounts.current(this) != null) {
            goHome();
            return;
        }

        setContentView(R.layout.activity_login);
        loginError = findViewById(R.id.loginError);

        findViewById(R.id.googleButton).setOnClickListener(v -> {
            signInMode = "register";
            startGoogleSignIn();
        });
        findViewById(R.id.loginButton).setOnClickListener(v -> {
            signInMode = "login";
            startGoogleSignIn();
        });
        renderAccounts();
    }

    private void renderAccounts() {
        LinearLayout accountList = findViewById(R.id.accountList);
        View accountsSection = findViewById(R.id.accountsSection);
        accountList.removeAllViews();
        org.json.JSONArray accounts = Accounts.list(this);
        accountsSection.setVisibility(accounts.length() > 0 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < accounts.length(); i++) {
            JSONObject account = accounts.optJSONObject(i);
            if (account != null) {
                accountList.addView(buildAccountRow(account));
            }
        }
    }

    private View buildAccountRow(JSONObject account) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.card_soft);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(8);
        row.setLayoutParams(params);

        TextView avatar = new TextView(this);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        avatar.setBackgroundResource(R.drawable.circle_soft);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextColor(0xFFFFFFFF);
        avatar.setTextSize(17f);
        avatar.setTypeface(Typeface.DEFAULT_BOLD);
        avatar.setText(Accounts.initial(account.optString("name")));
        row.addView(avatar);

        LinearLayout column = new LinearLayout(this);
        LinearLayout.LayoutParams columnParams =
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        columnParams.leftMargin = dp(12);
        column.setLayoutParams(columnParams);
        column.setOrientation(LinearLayout.VERTICAL);
        row.addView(column);

        TextView name = new TextView(this);
        name.setText(account.optString("name", "Cuenta"));
        name.setTextColor(color(R.color.textPrimary));
        name.setTextSize(15f);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        column.addView(name);

        TextView mail = new TextView(this);
        mail.setText(account.optString("email", ""));
        mail.setTextColor(color(R.color.textMuted));
        mail.setTextSize(12f);
        mail.setPadding(0, dp(2), 0, 0);
        column.addView(mail);

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextColor(color(R.color.textDim));
        chevron.setTextSize(20f);
        row.addView(chevron);

        row.setOnClickListener(v -> {
            // Entrada rápida a una cuenta ya usada en este teléfono.
            // Si se desloguearon en Firebase, hay que volver a verificar identidad.
            if (FirebaseAuth.getInstance().getCurrentUser() != null) {
                Accounts.login(this, account.optString("id"));
                decideNext();
            } else {
                signInMode = "login";
                startGoogleSignIn();
            }
        });
        return row;
    }

    /** Login real: Credential Manager pide el token a Google, Firebase lo valida. */
    private void startGoogleSignIn() {
        String serverClientId = webClientId();
        if (serverClientId == null || serverClientId.isEmpty()) {
            showError("Falta activar 'Google' en Firebase Authentication y volver a bajar el google-services.json");
            return;
        }

        CredentialManager manager = CredentialManager.create(this);
        GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                .setServerClientId(serverClientId)
                .setFilterByAuthorizedAccounts(false)
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();

        Executor executor = command -> command.run();
        manager.getCredentialAsync(this, request, new CancellationSignal(), executor,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        Credential credential = response.getCredential();
                        runOnUiThread(() -> {
                            if (credential instanceof CustomCredential
                                    && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                            .equals(credential.getType())) {
                                GoogleIdTokenCredential google =
                                        GoogleIdTokenCredential.createFrom(
                                                ((CustomCredential) credential).getData());
                                firebaseSignIn(
                                        google.getIdToken(),
                                        google.getId(),
                                        google.getDisplayName());
                            } else {
                                showError("La cuenta no es de Google");
                            }
                        });
                    }

                    @Override
                    public void onError(GetCredentialException e) {
                        runOnUiThread(() -> {
                            if (e instanceof NoCredentialException) {
                                showError("No hay ninguna cuenta de Google en este teléfono. Agregá una en Ajustes, Cuentas y respaldo.");
                            } else if (e instanceof GetCredentialCancellationException) {
                                // El usuario canceló: no mostrar error.
                            } else {
                                showError("No pude conectar con Google: " + e.getMessage());
                            }
                        });
                    }
                });
    }

    private void firebaseSignIn(String idToken, String email, String displayName) {
        if (idToken == null || idToken.isEmpty()) {
            showError("Token de Google vacío");
            return;
        }
        Log.w(TAG, "firebaseSignIn: token ok, validando con Firebase");
        FirebaseAuth.getInstance()
                .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                .addOnCompleteListener(this, task -> {
                    if (!task.isSuccessful()) {
                        Exception ex = task.getException();
                        Log.w(TAG, "firebaseSignIn falló: " + (ex == null ? "?" : ex));
                        showError("Google no validó la cuenta. Probá de nuevo.");
                        return;
                    }
                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                    if (user == null) {
                        showError("Sesión de Firebase vacía");
                        return;
                    }
                    Log.w(TAG, "firebaseSignIn ok uid=" + user.getUid());
                    JSONObject account = Accounts.loginFirebase(this, user.getUid(),
                            user.getEmail(), user.getDisplayName());
                    if (account == null) {
                        showError("No pude crear la cuenta local");
                        return;
                    }
                    decideNext();
                });
    }

    /** Después del login: si la cuenta no tiene plan, vamos al registro de datos. */
    private void decideNext() {
        boolean registerMode = "register".equals(signInMode);
        if (Goals.loadProfile(this, Accounts.currentId(this)) != null) {
            if (registerMode) {
                toast("Ya tenés tu plan, entrando directo");
            }
            goHome();
            return;
        }
        if (!registerMode) {
            toast("Primero completá tus datos");
        }
        Intent intent = new Intent(this, OnboardingActivity.class);
        startActivity(intent);
        finish();
    }

    private String signInMode = "login";

    private static final String TAG = "CalFreeLogin";

    /** ID de cliente web generado por el plugin de google-services. */
    private String webClientId() {
        int resId = getResources().getIdentifier("default_web_client_id", "string",
                getPackageName());
        return resId == 0 ? null : getString(resId);
    }

    private void showError(String message) {
        loginError.setText(message);
        loginError.setVisibility(View.VISIBLE);
        toast(message);
    }

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private int color(int resId) {
        return getResources().getColor(resId, getTheme());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
