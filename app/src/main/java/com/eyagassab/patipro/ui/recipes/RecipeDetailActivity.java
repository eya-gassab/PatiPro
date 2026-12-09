package com.eyagassab.patipro.ui.recipes;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.Recipe;
import com.eyagassab.patipro.data.model.RecipeIngredientDetail;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.domain.CostCalculator;
import com.eyagassab.patipro.ui.common.EdgeToEdgeHelper;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Détail d'une recette : décomposition du prix de revient ingrédient par ingrédient
 * (quantité, coût, part du total), frais annexes, coût par part et prix conseillé.
 */
public class RecipeDetailActivity extends AppCompatActivity {

    private static final String EXTRA_RECIPE_ID = "recipe_id";

    private RecipeDetailViewModel viewModel;
    private long recipeId;

    private MaterialToolbar toolbar;
    private LinearLayout linesContainer;
    private String recipeName = "";

    public static Intent newIntent(Context context, long recipeId) {
        return new Intent(context, RecipeDetailActivity.class).putExtra(EXTRA_RECIPE_ID, recipeId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recipe_detail);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.root));
        recipeId = getIntent().getLongExtra(EXTRA_RECIPE_ID, 0);

        toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        linesContainer = findViewById(R.id.lines_container);
        findViewById(R.id.edit_button).setOnClickListener(v ->
                startActivity(RecipeFormActivity.newIntent(this, recipeId)));
        findViewById(R.id.delete_button).setOnClickListener(v -> confirmDelete());

        viewModel = new ViewModelProvider(this).get(RecipeDetailViewModel.class);
        viewModel.getDetail(recipeId).observe(this, this::show);
    }

    private void show(RecipeDetailViewModel.Detail detail) {
        if (detail.cost == null) {
            finish(); // la recette n'existe plus
            return;
        }
        RecipeWithCost cost = detail.cost;
        Recipe recipe = cost.recipe;
        recipeName = recipe.name;
        toolbar.setTitle(recipe.name);

        this.<TextView>findViewById(R.id.suggested_label).setText(
                getString(R.string.recipe_suggested_with_margin, QuantityFormat.percent(recipe.marginPercent)));
        this.<TextView>findViewById(R.id.suggested_price).setText(MoneyFormat.format(cost.suggestedPrice));
        this.<TextView>findViewById(R.id.summary).setText(
                getResources().getQuantityString(R.plurals.portions_count, recipe.portions, recipe.portions)
                        + " · " + getString(R.string.recipe_cost_per_portion) + " "
                        + MoneyFormat.format(cost.costPerPortion));

        showLines(detail.lines, cost.costPrice);
        this.<TextView>findViewById(R.id.ingredients_cost).setText(MoneyFormat.format(cost.ingredientsCost));
        this.<TextView>findViewById(R.id.extra_costs).setText(MoneyFormat.format(recipe.extraCosts));
        this.<TextView>findViewById(R.id.cost_price).setText(MoneyFormat.format(cost.costPrice));
        this.<TextView>findViewById(R.id.cost_per_portion).setText(MoneyFormat.format(cost.costPerPortion));

        boolean hasNotes = !TextUtils.isEmpty(recipe.notes);
        findViewById(R.id.notes_card).setVisibility(hasNotes ? View.VISIBLE : View.GONE);
        this.<TextView>findViewById(R.id.notes).setText(recipe.notes);
    }

    /** Une ligne par ingrédient, du plus coûteux au moins coûteux, avec sa part du prix de revient. */
    private void showLines(List<RecipeIngredientDetail> lines, double costPrice) {
        List<RecipeIngredientDetail> sorted = new ArrayList<>(lines);
        sorted.sort((a, b) -> Double.compare(b.getCost(), a.getCost()));
        linesContainer.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (RecipeIngredientDetail line : sorted) {
            View row = inflater.inflate(R.layout.item_cost_line, linesContainer, false);
            double share = CostCalculator.sharePercent(line.getCost(), costPrice);
            ((TextView) row.findViewById(R.id.name)).setText(line.ingredientName);
            ((TextView) row.findViewById(R.id.cost)).setText(MoneyFormat.format(line.getCost()));
            ((TextView) row.findViewById(R.id.quantity)).setText(QuantityFormat.withUnit(line.quantity, line.unit));
            ((TextView) row.findViewById(R.id.share)).setText(QuantityFormat.percent(share));
            ((ProgressBar) row.findViewById(R.id.share_bar)).setProgress((int) Math.round(share * 10));
            linesContainer.addView(row);
        }
        findViewById(R.id.no_ingredient).setVisibility(lines.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.recipe_delete_title)
                .setMessage(getString(R.string.recipe_delete_message, recipeName))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        viewModel.delete(orderCount -> {
                            if (orderCount == 0) {
                                Toast.makeText(this, R.string.recipe_deleted, Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                new MaterialAlertDialogBuilder(this)
                                        .setTitle(R.string.delete_impossible_title)
                                        .setMessage(getResources().getQuantityString(
                                                R.plurals.recipe_used_in_orders, orderCount, orderCount))
                                        .setPositiveButton(R.string.action_ok, null)
                                        .show();
                            }
                        }))
                .show();
    }
}
