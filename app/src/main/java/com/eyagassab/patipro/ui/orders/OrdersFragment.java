package com.eyagassab.patipro.ui.orders;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.ui.common.EmptyState;
import com.eyagassab.patipro.util.MoneyFormat;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Onglet « Commandes » : suivi des commandes, filtres par statut et actions rapides. */
public class OrdersFragment extends Fragment implements OrderAdapter.Listener {

    private static final int[] FILTER_CHIPS = {R.id.filter_all, R.id.filter_to_prepare,
            R.id.filter_ready, R.id.filter_delivered, R.id.filter_unpaid};
    private static final int[] FILTER_LABELS = {R.string.filter_all, R.string.filter_to_prepare,
            R.string.filter_ready, R.string.filter_delivered, R.string.filter_unpaid};

    private OrdersViewModel viewModel;
    private View fab;

    public OrdersFragment() {
        super(R.layout.fragment_orders);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(OrdersViewModel.class);
        RecyclerView list = view.findViewById(R.id.list);
        View emptyState = view.findViewById(R.id.empty_state);
        ChipGroup filterGroup = view.findViewById(R.id.filter_group);
        fab = view.findViewById(R.id.fab);

        OrderAdapter adapter = new OrderAdapter(this);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        View.OnClickListener addOrder = v -> startActivity(OrderFormActivity.newIntent(requireContext(), 0));
        fab.setOnClickListener(addOrder);
        EmptyState.bind(emptyState, R.drawable.ic_orders, R.string.orders_empty, R.string.order_add, addOrder);

        filterGroup.check(FILTER_CHIPS[viewModel.getFilter().ordinal()]);
        filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            for (int i = 0; i < FILTER_CHIPS.length; i++) {
                if (checkedIds.contains(FILTER_CHIPS[i])) {
                    viewModel.setFilter(OrdersViewModel.Filter.values()[i]);
                }
            }
        });

        viewModel.getAllOrders().observe(getViewLifecycleOwner(), all -> updateFilterCounts(filterGroup, all));
        viewModel.getFilteredOrders().observe(getViewLifecycleOwner(), orders -> {
            adapter.submitList(orders);
            boolean empty = orders.isEmpty();
            boolean noOrderAtAll = viewModel.getFilter() == OrdersViewModel.Filter.ALL;
            EmptyState.setMessage(emptyState,
                    noOrderAtAll ? R.string.orders_empty : R.string.orders_empty_filter, noOrderAtAll);
            emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            list.setVisibility(empty ? View.GONE : View.VISIBLE);
        });
    }

    /** Affiche le nombre de commandes de chaque filtre : « À préparer (2) ». */
    private void updateFilterCounts(ChipGroup group, List<OrderWithCost> all) {
        OrdersViewModel.Filter[] filters = OrdersViewModel.Filter.values();
        for (int i = 0; i < FILTER_CHIPS.length; i++) {
            Chip chip = group.findViewById(FILTER_CHIPS[i]);
            chip.setText(getString(R.string.filter_with_count, getString(FILTER_LABELS[i]),
                    OrdersViewModel.count(all, filters[i])));
        }
    }

    @Override
    public void onOrderClick(CustomerOrder order) {
        startActivity(OrderFormActivity.newIntent(requireContext(), order.id));
    }

    @Override
    public void onAdvanceStatus(CustomerOrder order) {
        CustomerOrder previous = new CustomerOrder(order);
        viewModel.advanceStatus(order);
        showUndo(getString(order.status == OrderStatus.A_PREPARER
                ? R.string.order_marked_ready : R.string.order_marked_delivered, order.clientName), previous);
    }

    @Override
    public void onSettle(OrderWithCost item) {
        CustomerOrder previous = new CustomerOrder(item.order);
        viewModel.settle(item.order);
        showUndo(getString(R.string.order_settled_message,
                MoneyFormat.format(item.remainingToPay), item.order.clientName), previous);
    }

    private void showUndo(String message, CustomerOrder previous) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG)
                .setAnchorView(fab)
                .setAction(R.string.action_undo, v -> viewModel.restore(previous))
                .show();
    }
}
