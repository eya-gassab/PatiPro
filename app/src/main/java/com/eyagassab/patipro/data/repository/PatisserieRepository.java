package com.eyagassab.patipro.data.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.Transformations;

import com.eyagassab.patipro.data.dao.IngredientDao;
import com.eyagassab.patipro.data.dao.OrderDao;
import com.eyagassab.patipro.data.dao.RecipeDao;
import com.eyagassab.patipro.data.dao.RecipeIngredientDao;
import com.eyagassab.patipro.data.db.AppDatabase;
import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.entity.RecipeIngredient;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.model.RecipeWithCost;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

/**
 * Point d'accès unique aux données pour les ViewModels.
 *
 * <p>Les lectures renvoient des {@link LiveData} (exécutées en arrière-plan par Room).
 * Les écritures passent par un {@link ExecutorService} : jamais d'accès base sur le
 * thread principal. Les résultats éventuels sont renvoyés sur le thread principal.</p>
 */
public class PatisserieRepository {

    /** Résultat d'une opération en arrière-plan, reçu sur le thread principal. */
    public interface ResultCallback<T> {
        void onResult(T result);
    }

    private static volatile PatisserieRepository instance;

    private final AppDatabase database;
    private final IngredientDao ingredientDao;
    private final RecipeDao recipeDao;
    private final RecipeIngredientDao recipeIngredientDao;
    private final OrderDao orderDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private PatisserieRepository(Context context) {
        database = AppDatabase.getInstance(context);
        ingredientDao = database.ingredientDao();
        recipeDao = database.recipeDao();
        recipeIngredientDao = database.recipeIngredientDao();
        orderDao = database.orderDao();
    }

    public static PatisserieRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (PatisserieRepository.class) {
                if (instance == null) {
                    instance = new PatisserieRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    // ---------------------------------------------------------------- Ingrédients

    /** Ingrédients triés par ordre alphabétique français. */
    public LiveData<List<Ingredient>> getIngredients() {
        return sortedByName(ingredientDao.getAll(), ingredient -> ingredient.name);
    }

    public LiveData<Ingredient> getIngredient(long id) {
        return ingredientDao.getById(id);
    }

    /**
     * Crée (id = 0) ou met à jour un ingrédient.
     *
     * @param callback reçoit {@code false} si un autre ingrédient porte déjà ce nom
     */
    public void saveIngredient(Ingredient ingredient, @Nullable ResultCallback<Boolean> callback) {
        executor.execute(() -> {
            boolean saved = database.runInTransaction(() -> {
                ingredient.name = ingredient.name.trim();
                for (String other : ingredientDao.getOtherNames(ingredient.id)) {
                    if (other.trim().equalsIgnoreCase(ingredient.name)) {
                        return false;
                    }
                }
                if (ingredient.id == 0) {
                    ingredient.id = ingredientDao.insert(ingredient);
                } else {
                    ingredientDao.update(ingredient);
                }
                return true;
            });
            post(callback, saved);
        });
    }

    /**
     * Supprime un ingrédient s'il n'est utilisé dans aucune recette.
     *
     * @param callback reçoit le nombre de recettes qui l'utilisent (0 = supprimé)
     */
    public void deleteIngredient(Ingredient ingredient, @Nullable ResultCallback<Integer> callback) {
        executor.execute(() -> {
            int usage = database.runInTransaction(() -> {
                int count = ingredientDao.countRecipesUsing(ingredient.id);
                if (count == 0) {
                    ingredientDao.delete(ingredient);
                }
                return count;
            });
            post(callback, usage);
        });
    }

    // ---------------------------------------------------------------- Recettes

    /** Recettes triées par ordre alphabétique français. */
    public LiveData<List<Recipe>> getRecipes() {
        return sortedByName(recipeDao.getAll(), recipe -> recipe.name);
    }

    public LiveData<Recipe> getRecipe(long id) {
        return recipeDao.getById(id);
    }

    /**
     * Recettes avec leurs coûts calculés à la volée : la liste est recalculée dès qu'une
     * recette, une ligne d'ingrédient ou le prix d'un ingrédient change.
     */
    public LiveData<List<RecipeWithCost>> getRecipesWithCost() {
        LiveData<List<Recipe>> recipes = getRecipes();
        LiveData<List<RecipeIngredientDetail>> lines = recipeIngredientDao.getAllDetails();
        MediatorLiveData<List<RecipeWithCost>> result = new MediatorLiveData<>();
        Runnable combine = () -> {
            if (recipes.getValue() != null && lines.getValue() != null) {
                result.setValue(RecipeWithCost.combine(recipes.getValue(), lines.getValue()));
            }
        };
        result.addSource(recipes, ignored -> combine.run());
        result.addSource(lines, ignored -> combine.run());
        return result;
    }

    /** Lignes d'ingrédients détaillées d'une recette. */
    public LiveData<List<RecipeIngredientDetail>> getRecipeLines(long recipeId) {
        return recipeIngredientDao.getDetailsForRecipe(recipeId);
    }

    /**
     * Crée ou met à jour une recette et remplace ses lignes d'ingrédients, en une transaction.
     *
     * @param callback reçoit l'identifiant de la recette
     */
    public void saveRecipe(Recipe recipe, List<RecipeIngredient> lines,
                           @Nullable ResultCallback<Long> callback) {
        executor.execute(() -> {
            database.runInTransaction(() -> {
                if (recipe.id == 0) {
                    recipe.id = recipeDao.insert(recipe);
                } else {
                    recipeDao.update(recipe);
                    recipeIngredientDao.deleteForRecipe(recipe.id);
                }
                for (RecipeIngredient line : lines) {
                    line.id = 0;
                    line.recipeId = recipe.id;
                }
                recipeIngredientDao.insertAll(lines);
            });
            post(callback, recipe.id);
        });
    }

    /**
     * Supprime une recette (et ses lignes) si aucune commande ne la référence.
     *
     * @param callback reçoit le nombre de commandes liées (0 = supprimée)
     */
    public void deleteRecipe(Recipe recipe, @Nullable ResultCallback<Integer> callback) {
        executor.execute(() -> {
            int usage = database.runInTransaction(() -> {
                int count = recipeDao.countOrdersUsing(recipe.id);
                if (count == 0) {
                    recipeDao.delete(recipe);
                }
                return count;
            });
            post(callback, usage);
        });
    }

    // ---------------------------------------------------------------- Commandes

    /**
     * Commandes (triées par date de livraison) avec leurs montants calculés à la volée :
     * recalculées dès qu'une commande, une recette ou un prix d'ingrédient change.
     */
    public LiveData<List<OrderWithCost>> getOrdersWithCost() {
        LiveData<List<CustomerOrder>> orders = orderDao.getAll();
        LiveData<List<RecipeWithCost>> recipes = getRecipesWithCost();
        MediatorLiveData<List<OrderWithCost>> result = new MediatorLiveData<>();
        Runnable combine = () -> {
            if (orders.getValue() != null && recipes.getValue() != null) {
                result.setValue(OrderWithCost.combine(orders.getValue(), recipes.getValue()));
            }
        };
        result.addSource(orders, ignored -> combine.run());
        result.addSource(recipes, ignored -> combine.run());
        return result;
    }

    public LiveData<CustomerOrder> getOrder(long id) {
        return orderDao.getById(id);
    }

    /**
     * Crée (id = 0) ou met à jour une commande.
     *
     * @param callback reçoit l'identifiant de la commande
     */
    public void saveOrder(CustomerOrder order, @Nullable ResultCallback<Long> callback) {
        executor.execute(() -> {
            if (order.id == 0) {
                order.createdAt = System.currentTimeMillis();
                order.id = orderDao.insert(order);
            } else {
                orderDao.update(order);
            }
            post(callback, order.id);
        });
    }

    public void deleteOrder(CustomerOrder order) {
        executor.execute(() -> orderDao.delete(order));
    }

    public void updateOrderStatus(long orderId, OrderStatus status) {
        executor.execute(() -> orderDao.updateStatus(orderId, status));
    }

    /** Encaisse le reste à payer d'une commande. */
    public void settleOrder(long orderId) {
        executor.execute(() -> orderDao.settle(orderId));
    }

    /**
     * Trie par nom selon l'ordre alphabétique français (accents et ligatures compris :
     * « Œufs » entre « Levure » et « Sucre »), ce que SQLite ne sait pas faire.
     */
    private static <T> LiveData<List<T>> sortedByName(LiveData<List<T>> source, Function<T, String> name) {
        return Transformations.map(source, list -> {
            Collator collator = Collator.getInstance(Locale.FRENCH);
            collator.setStrength(Collator.PRIMARY);
            List<T> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> collator.compare(name.apply(a), name.apply(b)));
            return sorted;
        });
    }

    private <T> void post(@Nullable ResultCallback<T> callback, T result) {
        if (callback != null) {
            mainHandler.post(() -> callback.onResult(result));
        }
    }
}
