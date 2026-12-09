package com.eyagassab.patipro.ui.recipes;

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

/** Onglet « Recettes » : gâteaux et leur prix de revient. */
public class RecipesFragment extends Fragment {

    public RecipesFragment() {
        super(R.layout.fragment_recipes);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView list = view.findViewById(R.id.list);
        View emptyState = view.findViewById(R.id.empty_state);

        RecipeAdapter adapter = new RecipeAdapter(item ->
                startActivity(RecipeDetailActivity.newIntent(requireContext(), item.recipe.id)));
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        View.OnClickListener addRecipe = v -> startActivity(RecipeFormActivity.newIntent(requireContext(), 0));
        view.findViewById(R.id.fab).setOnClickListener(addRecipe);
        EmptyState.bind(emptyState, R.drawable.ic_cake, R.string.recipes_empty, R.string.recipe_add, addRecipe);

        RecipesViewModel viewModel = new ViewModelProvider(this).get(RecipesViewModel.class);
        viewModel.getRecipes().observe(getViewLifecycleOwner(), recipes -> {
            adapter.submitList(recipes);
            boolean empty = recipes.isEmpty();
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            list.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }
}
