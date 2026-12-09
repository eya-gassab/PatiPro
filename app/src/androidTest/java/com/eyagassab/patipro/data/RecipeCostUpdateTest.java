package com.eyagassab.patipro.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.eyagassab.patipro.data.db.AppDatabase;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.entity.RecipeIngredient;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.model.RecipeWithCost;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Vérifie sur une vraie base Room (en mémoire) que modifier le prix d'un ingrédient
 * ré-émet les lignes des recettes, et donc met à jour leur prix de revient.
 */
@RunWith(AndroidJUnit4.class)
public class RecipeCostUpdateTest {

    private static final double DELTA = 1e-9;

    private AppDatabase db;

    @Before
    public void createDatabase() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
    }

    @After
    public void closeDatabase() {
        db.close();
    }

    @Test
    public void changingIngredientPrice_updatesRecipeCost() throws InterruptedException {
        Ingredient chocolate = new Ingredient("Chocolat noir", Ingredient.UNIT_GRAM, 200, 6.5);
        chocolate.id = db.ingredientDao().insert(chocolate);
        Recipe cake = new Recipe("Gâteau au chocolat", 8, 2.0, 40, null);
        cake.id = db.recipeDao().insert(cake);
        db.recipeIngredientDao().insertAll(
                Collections.singletonList(new RecipeIngredient(cake.id, chocolate.id, 200)));

        BlockingQueue<List<RecipeIngredientDetail>> emissions = new LinkedBlockingQueue<>();
        LiveData<List<RecipeIngredientDetail>> lines = db.recipeIngredientDao().getAllDetails();
        Observer<List<RecipeIngredientDetail>> observer = emissions::add;
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> lines.observeForever(observer));

        try {
            RecipeWithCost before = cost(cake, emissions.poll(5, TimeUnit.SECONDS));
            assertEquals(8.5, before.costPrice, DELTA);      // 6,500 + 2,000
            assertEquals(12.0, before.suggestedPrice, DELTA); // 11,900 → 12,000

            chocolate.packPrice = 8.0; // le chocolat augmente
            db.ingredientDao().update(chocolate);

            RecipeWithCost after = cost(cake, emissions.poll(5, TimeUnit.SECONDS));
            assertEquals(10.0, after.costPrice, DELTA);
            assertEquals(14.0, after.suggestedPrice, DELTA);
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> lines.removeObserver(observer));
        }
    }

    private static RecipeWithCost cost(Recipe recipe, List<RecipeIngredientDetail> lines) {
        assertNotNull("Aucune émission de la base", lines);
        return RecipeWithCost.combine(Collections.singletonList(recipe), lines).get(0);
    }
}
