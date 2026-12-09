package com.eyagassab.patipro.ui.ingredients;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.Ingredient;
import com.eyagassab.patipro.domain.CostCalculator;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;

/** Liste des ingrédients : nom, paquet acheté et coût unitaire. */
public class IngredientAdapter extends ListAdapter<Ingredient, IngredientAdapter.ViewHolder> {

    /** Réaction au clic sur un ingrédient. */
    public interface OnIngredientClickListener {
        void onIngredientClick(Ingredient ingredient);
    }

    private final OnIngredientClickListener listener;

    public IngredientAdapter(OnIngredientClickListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /**
     * Coût unitaire lisible : « 0,023 DT / g (22,500 DT / kg) ».
     * Le prix au kg / au litre est ajouté car le prix au gramme est souvent minuscule.
     */
    public static String unitCostText(Context context, String unit, double packPrice, double packQuantity) {
        double unitCost = CostCalculator.unitCost(packPrice, packQuantity);
        if (Ingredient.UNIT_GRAM.equals(unit) || Ingredient.UNIT_ML.equals(unit)) {
            String bulkUnit = context.getString(Ingredient.UNIT_GRAM.equals(unit) ? R.string.unit_kg : R.string.unit_liter);
            return context.getString(R.string.ingredient_unit_cost_bulk, MoneyFormat.format(unitCost), unit,
                    MoneyFormat.format(unitCost * 1000), bulkUnit);
        }
        return context.getString(R.string.ingredient_unit_cost, MoneyFormat.format(unitCost), unit);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ingredient, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Ingredient ingredient = getItem(position);
        Context context = holder.itemView.getContext();
        holder.name.setText(ingredient.name);
        holder.pack.setText(context.getString(R.string.ingredient_pack,
                QuantityFormat.withUnit(ingredient.packQuantity, ingredient.unit),
                MoneyFormat.format(ingredient.packPrice)));
        holder.unitCost.setText(unitCostText(context, ingredient.unit, ingredient.packPrice, ingredient.packQuantity));
        holder.itemView.setOnClickListener(v -> listener.onIngredientClick(ingredient));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView pack;
        final TextView unitCost;

        ViewHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.name);
            pack = itemView.findViewById(R.id.pack);
            unitCost = itemView.findViewById(R.id.unit_cost);
        }
    }

    private static final DiffUtil.ItemCallback<Ingredient> DIFF = new DiffUtil.ItemCallback<Ingredient>() {
        @Override
        public boolean areItemsTheSame(@NonNull Ingredient oldItem, @NonNull Ingredient newItem) {
            return oldItem.id == newItem.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Ingredient oldItem, @NonNull Ingredient newItem) {
            return oldItem.name.equals(newItem.name)
                    && oldItem.unit.equals(newItem.unit)
                    && oldItem.packQuantity == newItem.packQuantity
                    && oldItem.packPrice == newItem.packPrice;
        }
    };
}
