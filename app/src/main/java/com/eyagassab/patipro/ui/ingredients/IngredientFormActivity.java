package com.eyagassab.patipro.ui.ingredients;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.ui.common.EdgeToEdgeHelper;
import com.eyagassab.patipro.ui.common.Forms;
import com.eyagassab.patipro.ui.common.NoFilterArrayAdapter;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.List;

/** Création / modification / suppression d'un ingrédient, avec aperçu du coût unitaire. */
public class IngredientFormActivity extends AppCompatActivity {

    private static final String EXTRA_INGREDIENT_ID = "ingredient_id";
    private static final List<String> UNITS =
            Arrays.asList(Ingredient.UNIT_GRAM, Ingredient.UNIT_ML, Ingredient.UNIT_PIECE);

    private IngredientsViewModel viewModel;
    private long ingredientId;
    private Ingredient loadedIngredient;

    private TextInputLayout nameLayout;
    private TextInputLayout unitLayout;
    private AutoCompleteTextView unitInput;
    private TextInputLayout packQuantityLayout;
    private TextInputLayout packPriceLayout;
    private TextView unitCostPreview;
    private MaterialButton saveButton;

    /** @param ingredientId identifiant de l'ingrédient à modifier, 0 pour en créer un */
    public static Intent newIntent(Context context, long ingredientId) {
        return new Intent(context, IngredientFormActivity.class).putExtra(EXTRA_INGREDIENT_ID, ingredientId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ingredient_form);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.root));
        viewModel = new ViewModelProvider(this).get(IngredientsViewModel.class);
        ingredientId = getIntent().getLongExtra(EXTRA_INGREDIENT_ID, 0);

        nameLayout = findViewById(R.id.name_layout);
        unitLayout = findViewById(R.id.unit_layout);
        unitInput = findViewById(R.id.unit_input);
        packQuantityLayout = findViewById(R.id.pack_quantity_layout);
        packPriceLayout = findViewById(R.id.pack_price_layout);
        unitCostPreview = findViewById(R.id.unit_cost_preview);
        saveButton = findViewById(R.id.save_button);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        unitInput.setAdapter(new NoFilterArrayAdapter<>(this, UNITS));
        unitInput.setOnItemClickListener((parent, view, position, id) -> onUnitChanged());
        if (savedInstanceState == null) {
            unitInput.setText(Ingredient.UNIT_GRAM, false);
        }

        Forms.clearErrorOnEdit(nameLayout, packQuantityLayout, packPriceLayout);
        packQuantityLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updatePreview));
        packPriceLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updatePreview));
        saveButton.setOnClickListener(v -> save());

        if (ingredientId != 0) {
            toolbar.setTitle(R.string.ingredient_edit);
            toolbar.inflateMenu(R.menu.menu_delete);
            toolbar.setOnMenuItemClickListener(item -> {
                confirmDelete();
                return true;
            });
            viewModel.getIngredient(ingredientId).observe(this, this::onIngredientLoaded);
        }
        onUnitChanged();
    }

    private void onIngredientLoaded(Ingredient ingredient) {
        if (ingredient == null) {
            finish(); // supprimé entre-temps
            return;
        }
        loadedIngredient = ingredient;
        if (!viewModel.isFormFilled()) {
            Forms.setText(nameLayout, ingredient.name);
            unitInput.setText(ingredient.unit, false);
            Forms.setText(packQuantityLayout, QuantityFormat.forInput(ingredient.packQuantity));
            Forms.setText(packPriceLayout, QuantityFormat.forInput(ingredient.packPrice));
            viewModel.setFormFilled();
            onUnitChanged();
        }
    }

    private void onUnitChanged() {
        packQuantityLayout.setSuffixText(selectedUnit());
        updatePreview();
    }

    private String selectedUnit() {
        String unit = unitInput.getText().toString();
        return UNITS.contains(unit) ? unit : Ingredient.UNIT_GRAM;
    }

    private void updatePreview() {
        double quantity = MoneyFormat.parse(Forms.text(packQuantityLayout));
        double price = MoneyFormat.parse(Forms.text(packPriceLayout));
        if (quantity > 0 && price > 0) {
            unitCostPreview.setText(getString(R.string.ingredient_unit_cost_preview,
                    IngredientAdapter.unitCostText(this, selectedUnit(), price, quantity)));
        } else {
            unitCostPreview.setText(R.string.ingredient_unit_cost_preview_empty);
        }
    }

    private void save() {
        String name = Forms.readRequired(nameLayout);
        double packQuantity = Forms.readPositive(packQuantityLayout);
        double packPrice = Forms.readPositive(packPriceLayout);
        unitLayout.setError(null);
        if (name == null || Double.isNaN(packQuantity) || Double.isNaN(packPrice)) {
            return;
        }
        Ingredient ingredient = new Ingredient(name, selectedUnit(), packQuantity, packPrice);
        ingredient.id = ingredientId;
        saveButton.setEnabled(false);
        viewModel.save(ingredient, saved -> {
            saveButton.setEnabled(true);
            if (saved) {
                Toast.makeText(this, R.string.ingredient_saved, Toast.LENGTH_SHORT).show();
                finish();
            } else {
                nameLayout.setError(getString(R.string.ingredient_name_taken));
                nameLayout.requestFocus();
            }
        });
    }

    private void confirmDelete() {
        if (loadedIngredient == null) {
            return;
        }
        Ingredient ingredient = loadedIngredient;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.ingredient_delete_title)
                .setMessage(getString(R.string.ingredient_delete_message, ingredient.name))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        viewModel.delete(ingredient, recipeCount -> {
                            if (recipeCount == 0) {
                                Toast.makeText(this, R.string.ingredient_deleted, Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                showDeleteRefused(recipeCount);
                            }
                        }))
                .show();
    }

    private void showDeleteRefused(int recipeCount) {
        if (isFinishing() || isDestroyed()) {
            return; // écran fermé pendant la vérification : pas de dialogue possible
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_impossible_title)
                .setMessage(getResources().getQuantityString(
                        R.plurals.ingredient_used_in_recipes, recipeCount, recipeCount))
                .setPositiveButton(R.string.action_ok, null)
                .show();
    }
}
