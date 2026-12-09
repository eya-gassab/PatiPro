package com.eyagassab.patipro.data.db;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.eyagassab.patipro.data.dao.IngredientDao;
import com.eyagassab.patipro.data.dao.OrderDao;
import com.eyagassab.patipro.data.dao.RecipeDao;
import com.eyagassab.patipro.data.dao.RecipeIngredientDao;
import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.entity.RecipeIngredient;

/**
 * Base de données Room de l'application (singleton).
 * Au tout premier lancement, elle est remplie avec les données de démonstration.
 */
@Database(entities = {Ingredient.class, Recipe.class, RecipeIngredient.class, CustomerOrder.class},
        version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "patipro.db";

    private static volatile AppDatabase instance;

    public abstract IngredientDao ingredientDao();

    public abstract RecipeDao recipeDao();

    public abstract RecipeIngredientDao recipeIngredientDao();

    public abstract OrderDao orderDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, DATABASE_NAME)
                            .addCallback(DEMO_DATA_CALLBACK)
                            .build();
                }
            }
        }
        return instance;
    }

    /**
     * Insère les données de démonstration à la création de la base, dans la même
     * transaction que la création des tables : elles sont visibles dès la première lecture.
     */
    private static final Callback DEMO_DATA_CALLBACK = new Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);
            new DemoDataSeeder(db).seed();
        }
    };
}
