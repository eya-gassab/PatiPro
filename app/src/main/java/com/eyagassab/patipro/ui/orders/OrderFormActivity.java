package com.eyagassab.patipro.ui.orders;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.data.model.RecipeWithCost;
import com.eyagassab.patipro.ui.common.EdgeToEdgeHelper;
import com.eyagassab.patipro.ui.common.Forms;
import com.eyagassab.patipro.ui.common.NoFilterArrayAdapter;
import com.eyagassab.patipro.util.DateFormat;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Création / modification d'une commande. Le prix est pré-rempli avec le prix conseillé
 * × quantité ; le coût de revient, le bénéfice et le reste à payer sont affichés en direct,
 * et une vente à perte demande une confirmation avant l'enregistrement.
 */
public class OrderFormActivity extends AppCompatActivity {

    private static final String EXTRA_ORDER_ID = "order_id";
    private static final int[] STATUS_CHIPS = {R.id.status_to_prepare, R.id.status_ready, R.id.status_delivered};

    private OrderFormViewModel viewModel;
    private long orderId;
    private CustomerOrder loadedOrder;
    private List<RecipeWithCost> recipes = Collections.emptyList();

    private TextInputLayout clientLayout;
    private TextInputLayout phoneLayout;
    private TextInputLayout recipeLayout;
    private AutoCompleteTextView recipeInput;
    private TextInputLayout quantityLayout;
    private TextInputLayout dateLayout;
    private TextInputLayout priceLayout;
    private TextInputLayout paidLayout;
    private ChipGroup statusGroup;
    private TextView noRecipe;
    private TextView liveTotalCost;
    private TextView liveProfit;
    private TextView liveRemaining;
    private TextView lossWarning;
    private MaterialButton saveButton;

    /** @param orderId identifiant de la commande à modifier, 0 pour en créer une */
    public static Intent newIntent(Context context, long orderId) {
        return new Intent(context, OrderFormActivity.class).putExtra(EXTRA_ORDER_ID, orderId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_form);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.root));
        viewModel = new ViewModelProvider(this).get(OrderFormViewModel.class);
        orderId = getIntent().getLongExtra(EXTRA_ORDER_ID, 0);
        bindViews();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        Forms.clearErrorOnEdit(clientLayout, quantityLayout, priceLayout, paidLayout);
        quantityLayout.getEditText().addTextChangedListener(Forms.afterChange(() -> {
            autoFillPrice(false);
            updateLive();
        }));
        priceLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updateLive));
        paidLayout.getEditText().addTextChangedListener(Forms.afterChange(this::updateLive));
        priceLayout.setEndIconOnClickListener(v -> autoFillPrice(true));
        recipeInput.setOnItemClickListener((parent, view, position, id) -> {
            viewModel.setRecipeId(recipes.get(position).recipe.id);
            recipeLayout.setError(null);
            autoFillPrice(false);
            updateLive();
        });

        dateLayout.getEditText().setOnClickListener(v -> showDatePicker());
        dateLayout.setEndIconOnClickListener(v -> showDatePicker());
        getSupportFragmentManager().setFragmentResultListener(DatePickerFragment.REQUEST_KEY, this,
                (key, result) -> {
                    viewModel.setDeliveryDate(result.getLong(DatePickerFragment.RESULT_DATE));
                    showDate();
                });
        saveButton.setOnClickListener(v -> save());

        if (orderId == 0) {
            if (savedInstanceState == null) {
                Forms.setText(quantityLayout, "1");
            }
        } else {
            toolbar.setTitle(R.string.order_edit);
            toolbar.inflateMenu(R.menu.menu_delete);
            toolbar.setOnMenuItemClickListener(item -> {
                confirmDelete();
                return true;
            });
            viewModel.getOrder(orderId).observe(this, this::onOrderLoaded);
        }
        viewModel.getRecipes().observe(this, this::onRecipesLoaded);
        showDate();
        updateLive();
    }

    private void bindViews() {
        clientLayout = findViewById(R.id.client_layout);
        phoneLayout = findViewById(R.id.phone_layout);
        recipeLayout = findViewById(R.id.recipe_layout);
        recipeInput = findViewById(R.id.recipe_input);
        quantityLayout = findViewById(R.id.quantity_layout);
        dateLayout = findViewById(R.id.date_layout);
        priceLayout = findViewById(R.id.price_layout);
        paidLayout = findViewById(R.id.paid_layout);
        statusGroup = findViewById(R.id.status_group);
        noRecipe = findViewById(R.id.no_recipe);
        liveTotalCost = findViewById(R.id.live_total_cost);
        liveProfit = findViewById(R.id.live_profit);
        liveRemaining = findViewById(R.id.live_remaining);
        lossWarning = findViewById(R.id.loss_warning);
        saveButton = findViewById(R.id.save_button);
    }

    // ------------------------------------------------------------ Chargement

    private void onRecipesLoaded(List<RecipeWithCost> list) {
        recipes = list;
        List<String> names = new ArrayList<>(list.size());
        for (RecipeWithCost recipe : list) {
            names.add(recipe.recipe.name);
        }
        recipeInput.setAdapter(new NoFilterArrayAdapter<>(this, names));
        RecipeWithCost selected = selectedRecipe();
        if (selected != null) {
            recipeInput.setText(selected.recipe.name, false);
        }
        noRecipe.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        saveButton.setEnabled(!list.isEmpty());
        autoFillPrice(false);
        updateLive();
    }

    private void onOrderLoaded(CustomerOrder order) {
        if (order == null) {
            finish(); // supprimée entre-temps
            return;
        }
        loadedOrder = order;
        if (viewModel.isFormFilled()) {
            return; // après une rotation : on garde la saisie en cours
        }
        Forms.setText(clientLayout, order.clientName);
        Forms.setText(phoneLayout, order.clientPhone);
        Forms.setText(quantityLayout, String.valueOf(order.quantity));
        viewModel.setRecipeId(order.recipeId);
        viewModel.setDeliveryDate(order.deliveryDate);
        viewModel.setAutoPriceText(null); // prix déjà convenu : on ne le remplace plus automatiquement
        Forms.setText(priceLayout, QuantityFormat.forInput(order.salePrice));
        Forms.setText(paidLayout, QuantityFormat.forInput(order.amountPaid));
        statusGroup.check(STATUS_CHIPS[order.status.ordinal()]);
        viewModel.setFormFilled();
        RecipeWithCost selected = selectedRecipe();
        if (selected != null) {
            recipeInput.setText(selected.recipe.name, false);
        }
        showDate();
        updateLive();
    }

    // ------------------------------------------------------------ Date

    private void showDatePicker() {
        if (getSupportFragmentManager().findFragmentByTag(DatePickerFragment.TAG) == null) {
            DatePickerFragment.newInstance(viewModel.getDeliveryDate())
                    .show(getSupportFragmentManager(), DatePickerFragment.TAG);
        }
    }

    private void showDate() {
        Forms.setText(dateLayout, DateFormat.format(viewModel.getDeliveryDate()));
    }

    // ------------------------------------------------------------ Prix et calcul en direct

    private RecipeWithCost selectedRecipe() {
        for (RecipeWithCost recipe : recipes) {
            if (recipe.recipe.id == viewModel.getRecipeId()) {
                return recipe;
            }
        }
        return null;
    }

    /** Quantité saisie, ou 0 si le champ est vide ou invalide. */
    private int quantity() {
        try {
            return Integer.parseInt(Forms.text(quantityLayout));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Pré-remplit le prix avec le prix conseillé × quantité, sauf si l'utilisatrice l'a modifié
     * à la main ({@code force} = bouton « Appliquer le prix conseillé »).
     */
    private void autoFillPrice(boolean force) {
        RecipeWithCost recipe = selectedRecipe();
        if (recipe == null) {
            priceLayout.setHelperText(null);
            return;
        }
        double suggested = recipe.suggestedPrice * Math.max(quantity(), 1);
        priceLayout.setHelperText(getString(R.string.order_suggested_price_helper, MoneyFormat.format(suggested)));
        String current = Forms.text(priceLayout);
        boolean typedByHand = !current.isEmpty() && !current.equals(viewModel.getAutoPriceText());
        if (force || !typedByHand) {
            String text = QuantityFormat.forInput(suggested);
            viewModel.setAutoPriceText(text);
            Forms.setText(priceLayout, text);
        }
    }

    private void updateLive() {
        CustomerOrder draft = buildOrder(Math.max(quantity(), 0), parseOrZero(priceLayout), parseOrZero(paidLayout));
        RecipeWithCost recipe = selectedRecipe();
        OrderWithCost live = new OrderWithCost(draft, recipe);

        liveTotalCost.setText(MoneyFormat.format(live.totalCost));
        liveProfit.setText(MoneyFormat.format(live.profit));
        liveRemaining.setText(MoneyFormat.format(live.remainingToPay));
        boolean showLoss = recipe != null && draft.salePrice > 0 && live.loss;
        liveProfit.setTextColor(ContextCompat.getColor(this,
                showLoss ? R.color.status_loss : R.color.status_delivered));
        lossWarning.setVisibility(showLoss ? View.VISIBLE : View.GONE);
    }

    private static double parseOrZero(TextInputLayout layout) {
        double value = MoneyFormat.parse(Forms.text(layout));
        return Double.isNaN(value) ? 0 : value;
    }

    private OrderStatus selectedStatus() {
        int checked = statusGroup.getCheckedChipId();
        for (int i = 0; i < STATUS_CHIPS.length; i++) {
            if (STATUS_CHIPS[i] == checked) {
                return OrderStatus.values()[i];
            }
        }
        return OrderStatus.A_PREPARER;
    }

    private CustomerOrder buildOrder(int quantity, double salePrice, double amountPaid) {
        CustomerOrder order = new CustomerOrder();
        order.id = orderId;
        order.clientName = Forms.text(clientLayout);
        String phone = Forms.text(phoneLayout);
        order.clientPhone = phone.isEmpty() ? null : phone;
        order.recipeId = viewModel.getRecipeId();
        order.quantity = quantity;
        order.deliveryDate = viewModel.getDeliveryDate();
        order.salePrice = salePrice;
        order.amountPaid = amountPaid;
        order.status = selectedStatus();
        order.createdAt = loadedOrder == null ? 0 : loadedOrder.createdAt;
        return order;
    }

    // ------------------------------------------------------------ Enregistrement

    private void save() {
        boolean valid = Forms.readRequired(clientLayout) != null;

        RecipeWithCost recipe = selectedRecipe();
        if (recipe == null) {
            recipeLayout.setError(getString(R.string.order_error_choose_recipe));
            valid = false;
        } else {
            recipeLayout.setError(null);
        }

        int quantity = quantity();
        if (quantity < 1) {
            quantityLayout.setError(getString(Forms.text(quantityLayout).isEmpty()
                    ? R.string.error_required : R.string.order_error_quantity));
            valid = false;
        }

        double salePrice = Forms.readPositive(priceLayout);
        double amountPaid = Forms.readNonNegative(paidLayout);
        valid &= !Double.isNaN(salePrice) && !Double.isNaN(amountPaid);
        if (valid && Math.round(amountPaid * 1000) > Math.round(salePrice * 1000)) {
            paidLayout.setError(getString(R.string.order_error_paid_too_high));
            valid = false;
        }

        if (!valid) {
            Toast.makeText(this, R.string.form_errors, Toast.LENGTH_SHORT).show();
            return;
        }
        CustomerOrder order = buildOrder(quantity, salePrice, amountPaid);
        OrderWithCost check = new OrderWithCost(order, recipe);
        if (check.loss) {
            new MaterialAlertDialogBuilder(this)
                    .setIcon(R.drawable.ic_warning)
                    .setTitle(R.string.order_loss_dialog_title)
                    .setMessage(getString(R.string.order_loss_dialog_message, MoneyFormat.format(salePrice),
                            MoneyFormat.format(check.totalCost), MoneyFormat.format(-check.profit)))
                    .setNegativeButton(R.string.order_loss_dialog_cancel, null)
                    .setPositiveButton(R.string.order_loss_dialog_confirm, (dialog, which) -> persist(order))
                    .show();
        } else {
            persist(order);
        }
    }

    private void persist(CustomerOrder order) {
        saveButton.setEnabled(false);
        viewModel.save(order, id -> {
            Toast.makeText(this, R.string.order_saved, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void confirmDelete() {
        if (loadedOrder == null) {
            return;
        }
        CustomerOrder order = loadedOrder;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.order_delete_title)
                .setMessage(getString(R.string.order_delete_message, order.clientName))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    viewModel.delete(order);
                    Toast.makeText(this, R.string.order_deleted, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }
}
