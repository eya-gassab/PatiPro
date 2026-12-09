package com.eyagassab.patipro.ui.onboarding;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.eyagassab.patipro.MainActivity;
import com.eyagassab.patipro.R;
import com.eyagassab.patipro.ui.common.EdgeToEdgeHelper;

/**
 * Écran d'accueil affiché au premier lancement uniquement : présente l'application en
 * trois points. « Commencer » mémorise qu'il a été vu (SharedPreferences) et ouvre l'application.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String PREFS = "patipro_prefs";
    private static final String KEY_DONE = "onboarding_done";

    /** Vrai tant que l'utilisatrice n'a pas appuyé sur « Commencer ». */
    public static boolean shouldShow(Context context) {
        return !prefs(context).getBoolean(KEY_DONE, false);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.root));
        findViewById(R.id.start_button).setOnClickListener(v -> {
            prefs(this).edit().putBoolean(KEY_DONE, true).apply();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
