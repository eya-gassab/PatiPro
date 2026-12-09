package com.eyagassab.patipro.ui.recipes;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.util.MoneyFormat;

/** Cartes des recettes : parts, prix de revient, coût par part et prix conseillé. */
public class RecipeAdapter extends ListAdapter<RecipeWithCost, RecipeAdapter.ViewHolder> {

    /** Réaction au clic sur une recette. */
    public interface OnRecipeClickListener {
        void onRecipeClick(RecipeWithCost recipe);
    }

    private final OnRecipeClickListener listener;

    public RecipeAdapter(OnRecipeClickListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recipe, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RecipeWithCost item = getItem(position);
        Resources res = holder.itemView.getResources();
        holder.name.setText(item.recipe.name);
        holder.subtitle.setText(res.getString(R.string.recipe_list_subtitle,
                res.getQuantityString(R.plurals.portions_count, item.recipe.portions, item.recipe.portions),
                res.getQuantityString(R.plurals.ingredients_count, item.ingredientCount, item.ingredientCount)));
        holder.costPrice.setText(MoneyFormat.format(item.costPrice));
        holder.costPerPortion.setText(MoneyFormat.format(item.costPerPortion));
        holder.suggestedPrice.setText(MoneyFormat.format(item.suggestedPrice));
        holder.itemView.setOnClickListener(v -> listener.onRecipeClick(item));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView subtitle;
        final TextView costPrice;
        final TextView costPerPortion;
        final TextView suggestedPrice;

        ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.name);
            subtitle = itemView.findViewById(R.id.subtitle);
            costPrice = itemView.findViewById(R.id.cost_price);
            costPerPortion = itemView.findViewById(R.id.cost_per_portion);
            suggestedPrice = itemView.findViewById(R.id.suggested_price);
        }
    }

    private static final DiffUtil.ItemCallback<RecipeWithCost> DIFF = new DiffUtil.ItemCallback<RecipeWithCost>() {
        @Override
        public boolean areItemsTheSame(@NonNull RecipeWithCost oldItem, @NonNull RecipeWithCost newItem) {
            return oldItem.recipe.id == newItem.recipe.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull RecipeWithCost oldItem, @NonNull RecipeWithCost newItem) {
            return oldItem.sameContentAs(newItem);
        }
    };
}
