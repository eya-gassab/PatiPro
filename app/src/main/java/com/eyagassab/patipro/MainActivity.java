package com.eyagassab.patipro;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.eyagassab.patipro.ui.dashboard.DashboardFragment;
import com.eyagassab.patipro.ui.ingredients.IngredientsFragment;
import com.eyagassab.patipro.ui.onboarding.OnboardingActivity;
import com.eyagassab.patipro.ui.orders.OrdersFragment;
import com.eyagassab.patipro.ui.recipes.RecipesFragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Écran principal : barre de navigation du bas avec les 4 onglets
 * Tableau de bord · Commandes · Recettes · Ingrédients.
 */
public class MainActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (OnboardingActivity.shouldShow(this)) {
            // Premier lancement : présentation de l'application avant les onglets.
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        EdgeToEdge.enable(this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        // La barre du haut absorbe la barre d'état ; la BottomNavigationView gère seule la barre de navigation.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, 0);
            findViewById(R.id.app_bar).setPadding(0, bars.top, 0, 0);
            return insets;
        });

        toolbar = findViewById(R.id.toolbar);
        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(this::onTabSelected);
        bottomNav.setOnItemReselectedListener(item -> { });

        // Après une rotation, le fragment affiché est restauré par le FragmentManager.
        // (setSelectedItemId ne déclencherait rien : le premier onglet est déjà sélectionné.)
        if (savedInstanceState == null) {
            onTabSelected(bottomNav.getMenu().findItem(R.id.nav_dashboard));
        }
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        if (toolbar == null) {
            return; // redirigé vers l'écran d'accueil
        }
        // L'onglet sélectionné n'est restauré qu'après onCreate : on synchronise le titre ici.
        toolbar.setTitle(bottomNav.getMenu().findItem(bottomNav.getSelectedItemId()).getTitle());
    }

    private boolean onTabSelected(@NonNull MenuItem item) {
        Fragment fragment = createFragment(item.getItemId());
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragment_container, fragment)
                .commit();
        toolbar.setTitle(item.getTitle());
        return true;
    }

    private static Fragment createFragment(@IdRes int itemId) {
        if (itemId == R.id.nav_orders) {
            return new OrdersFragment();
        } else if (itemId == R.id.nav_recipes) {
            return new RecipesFragment();
        } else if (itemId == R.id.nav_ingredients) {
            return new IngredientsFragment();
        }
        return new DashboardFragment();
    }
}
