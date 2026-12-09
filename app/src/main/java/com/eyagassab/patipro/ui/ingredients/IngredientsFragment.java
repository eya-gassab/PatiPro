package com.eyagassab.patipro.ui.ingredients;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.ui.common.EmptyState;

/** Onglet « Ingrédients » : prix d'achat des ingrédients et coût unitaire. */
public class IngredientsFragment extends Fragment {

    public IngredientsFragment() {
        super(R.layout.fragment_ingredients);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView list = view.findViewById(R.id.list);
        View emptyState = view.findViewById(R.id.empty_state);

        IngredientAdapter adapter = new IngredientAdapter(ingredient ->
                startActivity(IngredientFormActivity.newIntent(requireContext(), ingredient.id)));
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        View.OnClickListener addIngredient = v ->
                startActivity(IngredientFormActivity.newIntent(requireContext(), 0));
        view.findViewById(R.id.fab).setOnClickListener(addIngredient);
        EmptyState.bind(emptyState, R.drawable.ic_ingredients, R.string.ingredients_empty,
                R.string.ingredient_add, addIngredient);

        IngredientsViewModel viewModel = new ViewModelProvider(this).get(IngredientsViewModel.class);
        viewModel.getIngredients().observe(getViewLifecycleOwner(), ingredients -> {
            adapter.submitList(ingredients);
            boolean empty = ingredients.isEmpty();
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            list.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }
}
