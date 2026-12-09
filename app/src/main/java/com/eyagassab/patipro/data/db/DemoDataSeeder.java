package com.eyagassab.patipro.data.db;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import androidx.sqlite.db.SupportSQLiteDatabase;

import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.domain.CostCalculator;
import com.eyagassab.patipro.util.DateFormat;

import java.util.HashMap;
import java.util.Map;

/**
 * Données de démonstration (cahier des charges, section 8) insérées au premier lancement
 * pour que l'application soit immédiatement parlante. Les prix des commandes sont calculés
 * avec {@link CostCalculator}, exactement comme dans l'application.
 */
final class DemoDataSeeder {

    private final SupportSQLiteDatabase db;
    /** Ingrédient → {quantité du paquet, prix du paquet}. */
    private final Map<Long, double[]> packs = new HashMap<>();
    /** Recette → prix de revient d'un gâteau. */
    private final Map<Long, Double> costPrices = new HashMap<>();
    /** Recette → marge souhaitée (%). */
    private final Map<Long, Double> margins = new HashMap<>();

    DemoDataSeeder(SupportSQLiteDatabase db) {
        this.db = db;
    }

    void seed() {
        long farine = ingredient("Farine", Ingredient.UNIT_GRAM, 1000, 1.200);
        long sucre = ingredient("Sucre", Ingredient.UNIT_GRAM, 1000, 1.800);
        long beurre = ingredient("Beurre", Ingredient.UNIT_GRAM, 200, 4.500);
        long oeufs = ingredient("Œufs", Ingredient.UNIT_PIECE, 30, 13.500);
        long chocolat = ingredient("Chocolat noir", Ingredient.UNIT_GRAM, 200, 6.500);
        long creme = ingredient("Crème fraîche", Ingredient.UNIT_ML, 200, 3.200);
        ingredient("Lait", Ingredient.UNIT_ML, 1000, 1.350);
        long amandes = ingredient("Amandes", Ingredient.UNIT_GRAM, 500, 17.000);
        long levure = ingredient("Levure chimique", Ingredient.UNIT_GRAM, 10, 0.300);
        long fromage = ingredient("Fromage frais", Ingredient.UNIT_GRAM, 250, 6.000);

        long gateauChocolat = recipe("Gâteau au chocolat", 8, 2.000, 40,
                new long[]{farine, sucre, beurre, oeufs, chocolat, levure},
                new double[]{200, 150, 150, 4, 200, 10});
        long tarteAmandes = recipe("Tarte aux amandes", 10, 2.500, 50,
                new long[]{farine, beurre, sucre, amandes, oeufs},
                new double[]{250, 125, 150, 200, 3});
        long cheesecake = recipe("Cheesecake", 8, 3.000, 45,
                new long[]{fromage, sucre, oeufs, creme, beurre, farine},
                new double[]{500, 120, 3, 200, 80, 150});

        long today = DateFormat.today();
        double amiraPrice = suggestedPrice(gateauChocolat, 1);
        order("Amira", "22 123 456", gateauChocolat, 1, DateFormat.addDays(today, 2),
                amiraPrice, 10.000, OrderStatus.A_PREPARER);
        order("Sana", "98 765 432", cheesecake, 2, DateFormat.addDays(today, 5),
                suggestedPrice(cheesecake, 2), 0, OrderStatus.A_PREPARER);
        double yasminePrice = suggestedPrice(tarteAmandes, 1);
        order("Yasmine", null, tarteAmandes, 1, DateFormat.addDays(today, -1),
                yasminePrice, yasminePrice, OrderStatus.LIVRE);
        // Prix volontairement inférieur au prix de revient : illustre l'alerte « Vente à perte ».
        order("Nour", "55 246 810", gateauChocolat, 1, DateFormat.addDays(today, 1),
                12.000, 5.000, OrderStatus.PRET);
    }

    private long ingredient(String name, String unit, double packQuantity, double packPrice) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("unit", unit);
        values.put("packQuantity", packQuantity);
        values.put("packPrice", packPrice);
        long id = db.insert("ingredients", SQLiteDatabase.CONFLICT_ABORT, values);
        packs.put(id, new double[]{packQuantity, packPrice});
        return id;
    }

    private long recipe(String name, int portions, double extraCosts, double marginPercent,
                        long[] ingredientIds, double[] quantities) {
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("portions", portions);
        values.put("extraCosts", extraCosts);
        values.put("marginPercent", marginPercent);
        long recipeId = db.insert("recipes", SQLiteDatabase.CONFLICT_ABORT, values);

        double ingredientsCost = 0;
        for (int i = 0; i < ingredientIds.length; i++) {
            ContentValues line = new ContentValues();
            line.put("recipeId", recipeId);
            line.put("ingredientId", ingredientIds[i]);
            line.put("quantity", quantities[i]);
            db.insert("recipe_ingredients", SQLiteDatabase.CONFLICT_ABORT, line);

            double[] pack = packs.get(ingredientIds[i]);
            ingredientsCost += CostCalculator.lineCost(quantities[i], pack[1], pack[0]);
        }
        costPrices.put(recipeId, CostCalculator.costPrice(ingredientsCost, extraCosts));
        margins.put(recipeId, marginPercent);
        return recipeId;
    }

    /** Prix conseillé d'un gâteau × quantité. */
    private double suggestedPrice(long recipeId, int quantity) {
        return CostCalculator.suggestedPrice(costPrices.get(recipeId), margins.get(recipeId)) * quantity;
    }

    private void order(String client, String phone, long recipeId, int quantity, long deliveryDate,
                       double salePrice, double amountPaid, OrderStatus status) {
        ContentValues values = new ContentValues();
        values.put("clientName", client);
        values.put("clientPhone", phone);
        values.put("recipeId", recipeId);
        values.put("quantity", quantity);
        values.put("deliveryDate", deliveryDate);
        values.put("salePrice", salePrice);
        values.put("amountPaid", amountPaid);
        values.put("status", Converters.fromStatus(status));
        values.put("createdAt", System.currentTimeMillis());
        db.insert("orders", SQLiteDatabase.CONFLICT_ABORT, values);
    }
}
