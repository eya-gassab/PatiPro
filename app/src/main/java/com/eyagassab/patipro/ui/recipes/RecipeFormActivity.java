package com.eyagassab.patipro.ui.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.entity.RecipeIngredient;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.ui.common.EdgeToEdgeHelper;
import com.eyagassab.patipro.ui.common.Forms;
import com.eyagassab.patipro.ui.common.NoFilterArrayAdapter;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Création / modification d'une recette : informations générales, marge (curseur 0–150 %)
 * et liste dynamique d'ingrédients. Le prix de revient, le coût par part et le prix conseillé
 * sont recalculés en direct à chaque modification.
 */
public class RecipeFormActivity extends AppCompatActivity {

    private static final String EXTRA_RECIPE_ID = "recipe_id";
    private static final int MAX_MARGIN = 150;

    private RecipeFormViewModel viewModel;
    private long recipeId;

    private TextInputLayout nameLayout;
    private TextInputLayout portionsLayout;
    private TextInputLayout extraCostsLayout;
    private TextInputLayout notesLayout;
    private Slider marginSlider;
    private TextView marginLabel;
    private LinearLayout linesContainer;
    private TextView linesError;
    private TextView noIngredientAvailable;
    private MaterialButton addLineButton;
    private MaterialButton saveButton;
    private TextView liveCostPrice;
    private TextView liveCostPerPortion;
    private TextView liveSuggestedPrice;

    /** Ingrédients disponibles, dans l'ordre du menu déroulant. */
    private List<Ingredient> ingredients = Collections.emptyList();
    private final Map<Long, Ingredient> ingredientsById = new HashMap<>();

    /** @param recipeId identifiant de la recette à modifier, 0 pour en créer une */
    public static Intent newIntent(Context context, long recipeId) {
        return new Intent(context, RecipeFormActivity.class).putExtra(EXTRA_RECIPE_ID, recipeId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_form);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.root));
        viewModel = new ViewModelProvider(this).get(RecipeFormViewModel.class);
        recipeId = getIntent().getLongExtra(EXTRA_RECIPE_ID, 0);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        nameLayout = findViewById(R.id.name_layout);
        portionsLayout = findViewById(R.id.portions_layout);
        extraCostsLayout = findViewById(R.id.extra_costs_layout);
        notesLayout = findViewById(R.id.notes_layout);
        marginSlider = findViewById(R.id.margin_slider);
        marginLabel = findViewById(R.id.margin_label);
        linesContainer = findViewById(R.id.lines_container);
        linesError = findViewById(R.id.lines_error);
        noIngredientAvailable = findViewById(R.id.no_ingredient_available);
        addLineButton = findViewById(R.id.add_line_button);
        saveButton = findViewById(R.id.save_button);
        liveCostPrice = findViewById(R.id.live_cost_price);
        liveCostPerPortion = findViewById(R.id.live_cost_per_portion);
        liveSuggestedPrice = findViewById(R.id.live_suggested_price);

        Forms.clearErrorOnEdit(nameLayout, portionsLayout, extraCostsLayout);
        portionsLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updateLiveCosts));
        extraCostsLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updateLiveCosts));
        marginSlider.setLabelFormatter(QuantityFormat::percent);
        marginSlider.addOnChangeListener((slider, value, fromUser) -> updateLiveCosts());
        addLineButton.setOnClickListener(v -> addLine());
        saveButton.setOnClickListener(v -> save());

        viewModel.getIngredients().observe(this, this::onIngredientsLoaded);
        if (recipeId != 0) {
            toolbar.setTitle(R.string.recipe_edit);
            viewModel.getEditData(recipeId).observe(this, this::onRecipeLoaded);
        }
        updateLiveCosts();
    }

    private void onIngredientsLoaded(List<Ingredient> list) {
        ingredients = list;
        ingredientsById.clear();
        for (Ingredient ingredient : list) {
            ingredientsById.put(ingredient.id, ingredient);
        }
        boolean none = list.isEmpty();
        noIngredientAvailable.setVisibility(none ? View.VISIBLE : View.GONE);
        addLineButton.setEnabled(!none);
        rebuildLines();
    }

    private void onRecipeLoaded(RecipeFormViewModel.EditData data) {
        if (data.recipe == null) {
            finish(); // supprimée entre-temps
            return;
        }
        if (viewModel.isFormFilled()) {
            return; // déjà rempli (ex. après une rotation) : on garde la saisie en cours
        }
        Recipe recipe = data.recipe;
        Forms.setText(nameLayout, recipe.name);
        Forms.setText(portionsLayout, String.valueOf(recipe.portions));
        Forms.setText(extraCostsLayout, QuantityFormat.forInput(recipe.extraCosts));
        Forms.setText(notesLayout, recipe.notes);
        marginSlider.setValue(Math.max(0, Math.min(MAX_MARGIN, Math.round(recipe.marginPercent))));
        viewModel.fillLines(data.lines);
        rebuildLines();
    }

    // ------------------------------------------------------------ Lignes d'ingrédients

    /** Recrée toutes les lignes à partir du ViewModel (source de vérité). */
    private void rebuildLines() {
        linesContainer.removeAllViews();
        for (RecipeFormViewModel.Line line : viewModel.getLines()) {
            addLineView(line);
        }
        updateLiveCosts();
    }

    private void addLine() {
        linesError.setVisibility(View.GONE);
        View row = addLineView(viewModel.addLine());
        AutoCompleteTextView ingredientInput = row.findViewById(R.id.ingredient_input);
        ingredientInput.post(ingredientInput::showDropDown);
    }

    private View addLineView(RecipeFormViewModel.Line line) {
        View row = getLayoutInflater().inflate(R.layout.item_recipe_line_form, linesContainer, false);
        TextInputLayout ingredientLayout = row.findViewById(R.id.ingredient_layout);
        AutoCompleteTextView ingredientInput = row.findViewById(R.id.ingredient_input);
        TextInputLayout quantityLayout = row.findViewById(R.id.quantity_layout);
        EditText quantityInput = row.findViewById(R.id.quantity_input);

        List<String> names = new ArrayList<>(ingredients.size());
        for (Ingredient ingredient : ingredients) {
            names.add(ingredient.name);
        }
        ingredientInput.setAdapter(new NoFilterArrayAdapter<>(this, names));
        Ingredient selected = ingredientsById.get(line.ingredientId);
        if (selected != null) {
            ingredientInput.setText(selected.name, false);
            quantityLayout.setSuffixText(selected.unit);
        }
        ingredientInput.setOnItemClickListener((parent, view, position, id) -> {
            Ingredient ingredient = ingredients.get(position);
            line.ingredientId = ingredient.id;
            quantityLayout.setSuffixText(ingredient.unit);
            ingredientLayout.setError(null);
            updateLiveCosts();
            quantityInput.requestFocus();
        });

        quantityInput.setText(line.quantityText);
        quantityInput.addTextChangedListener(Forms.afterChange(() -> {
            line.quantityText = quantityInput.getText().toString();
            quantityLayout.setError(null);
            updateLiveCosts();
        }));

        row.findViewById(R.id.remove_button).setOnClickListener(v -> {
            viewModel.getLines().remove(line);
            linesContainer.removeView(row);
            updateLiveCosts();
        });
        linesContainer.addView(row);
        return row;
    }

    // ------------------------------------------------------------ Calcul en direct

    private void updateLiveCosts() {
        int margin = Math.round(marginSlider.getValue());
        marginLabel.setText(getString(R.string.recipe_margin_label, QuantityFormat.percent(margin)));

        List<RecipeIngredientDetail> costLines = new ArrayList<>();
        for (RecipeFormViewModel.Line line : viewModel.getLines()) {
            Ingredient ingredient = ingredientsById.get(line.ingredientId);
            double quantity = MoneyFormat.parse(line.quantityText);
            if (ingredient != null && quantity > 0) {
                RecipeIngredientDetail detail = new RecipeIngredientDetail();
                detail.quantity = quantity;
                detail.packPrice = ingredient.packPrice;
                detail.packQuantity = ingredient.packQuantity;
                costLines.add(detail);
            }
        }
        Recipe draft = new Recipe("", parsePortions(), MoneyFormat.parse(Forms.text(extraCostsLayout)),
                margin, null);
        RecipeWithCost cost = new RecipeWithCost(draft, costLines);
        liveCostPrice.setText(MoneyFormat.format(cost.costPrice));
        liveCostPerPortion.setText(MoneyFormat.format(cost.costPerPortion));
        liveSuggestedPrice.setText(MoneyFormat.format(cost.suggestedPrice));
    }

    /** Nombre de parts saisi, ou 0 si le champ est vide ou invalide. */
    private int parsePortions() {
        try {
            return Integer.parseInt(Forms.text(portionsLayout));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------ Enregistrement

    private void save() {
        boolean valid = true;

        String name = Forms.readRequired(nameLayout);
        valid &= name != null;

        int portions = parsePortions();
        if (Forms.text(portionsLayout).isEmpty()) {
            portionsLayout.setError(getString(R.string.error_required));
            valid = false;
        } else if (portions < 1) {
            portionsLayout.setError(getString(R.string.recipe_error_portions));
            valid = false;
        }

        double extraCosts = Forms.readNonNegative(extraCostsLayout);
        valid &= !Double.isNaN(extraCosts);

        List<RecipeIngredient> recipeLines = readLines();
        valid &= recipeLines != null;

        if (!valid) {
            Toast.makeText(this, R.string.recipe_form_errors, Toast.LENGTH_SHORT).show();
            return;
        }
        String notes = Forms.text(notesLayout);
        Recipe recipe = new Recipe(name, portions, extraCosts, Math.round(marginSlider.getValue()),
                notes.isEmpty() ? null : notes);
        recipe.id = recipeId;
        saveButton.setEnabled(false);
        viewModel.save(recipe, recipeLines, id -> {
            Toast.makeText(this, R.string.recipe_saved, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    /** Valide les lignes d'ingrédients ; {@code null} (et erreurs affichées) si l'une est invalide. */
    private List<RecipeIngredient> readLines() {
        List<RecipeFormViewModel.Line> lines = viewModel.getLines();
        if (lines.isEmpty()) {
            linesError.setVisibility(View.VISIBLE);
            return null;
        }
        boolean valid = true;
        Set<Long> seen = new HashSet<>();
        List<RecipeIngredient> result = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            RecipeFormViewModel.Line line = lines.get(i);
            View row = linesContainer.getChildAt(i);
            TextInputLayout ingredientLayout = row.findViewById(R.id.ingredient_layout);
            TextInputLayout quantityLayout = row.findViewById(R.id.quantity_layout);

            if (!ingredientsById.containsKey(line.ingredientId)) {
                ingredientLayout.setError(getString(R.string.recipe_error_choose_ingredient));
                valid = false;
            } else if (!seen.add(line.ingredientId)) {
                ingredientLayout.setError(getString(R.string.recipe_error_duplicate_ingredient));
                valid = false;
            } else {
                ingredientLayout.setError(null);
            }
            double quantity = Forms.readPositive(quantityLayout);
            if (Double.isNaN(quantity)) {
                valid = false;
            }
            if (valid) {
                result.add(new RecipeIngredient(recipeId, line.ingredientId, quantity));
            }
        }
        return valid ? result : null;
    }
}
