package com.eyagassab.patipro.ui.dashboard;

import android.content.res.Resources;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.domain.DashboardStats;
import com.eyagassab.patipro.ui.common.OrderDisplay;
import com.eyagassab.patipro.ui.orders.OrderFormActivity;
import com.eyagassab.patipro.util.DateFormat;
import com.eyagassab.patipro.util.MoneyFormat;
import com.eyagassab.patipro.util.QuantityFormat;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;

/**
 * Onglet « Tableau de bord » : alertes (retards, ventes à perte), argent à encaisser,
 * chiffres du mois, recette la plus rentable et prochaines livraisons.
 */
public class DashboardFragment extends Fragment {

    public DashboardFragment() {
        super(R.layout.fragment_dashboard);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        view.findViewById(R.id.fab).setOnClickListener(v ->
                startActivity(OrderFormActivity.newIntent(requireContext(), 0)));
        DashboardViewModel viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
        viewModel.getStats().observe(getViewLifecycleOwner(), stats -> show(view, stats));
    }

    private void show(View root, DashboardStats stats) {
        Resources res = getResources();
        String month = DateFormat.monthName(DateFormat.today());

        bindCard(root.findViewById(R.id.card_late), getString(R.string.dashboard_late),
                String.valueOf(stats.lateCount),
                getString(stats.lateCount > 0 ? R.string.dashboard_late_detail : R.string.dashboard_late_detail_none),
                stats.lateCount > 0);
        bindCard(root.findViewById(R.id.card_losses), getString(R.string.dashboard_losses),
                String.valueOf(stats.lossCount),
                getString(stats.lossCount > 0 ? R.string.dashboard_losses_detail : R.string.dashboard_losses_detail_none),
                stats.lossCount > 0);
        bindCard(root.findViewById(R.id.card_outstanding), getString(R.string.dashboard_outstanding),
                MoneyFormat.format(stats.outstanding), getString(R.string.dashboard_outstanding_detail), false);
        bindCard(root.findViewById(R.id.card_month_revenue), getString(R.string.dashboard_month_revenue, month),
                MoneyFormat.format(stats.monthRevenue),
                res.getQuantityString(R.plurals.dashboard_month_orders, stats.monthOrderCount, stats.monthOrderCount),
                false);
        bindCard(root.findViewById(R.id.card_month_profit), getString(R.string.dashboard_month_profit, month),
                MoneyFormat.format(stats.monthProfit), getString(R.string.dashboard_month_profit_detail),
                stats.monthProfit < 0);
        bindCard(root.findViewById(R.id.card_best_recipe), getString(R.string.dashboard_best_recipe),
                stats.bestRecipeName == null ? getString(R.string.dashboard_no_value) : stats.bestRecipeName,
                stats.bestRecipeName == null ? getString(R.string.dashboard_best_recipe_none)
                        : getString(R.string.dashboard_best_recipe_detail,
                        QuantityFormat.percent(stats.bestRecipeMarginPercent)),
                false);

        showUpcoming(root, stats);
    }

    /** Remplit une carte ; {@code alert} la passe en rouge. */
    private void bindCard(View card, String label, String value, String detail, boolean alert) {
        ((TextView) card.findViewById(R.id.stat_label)).setText(label);
        TextView valueView = card.findViewById(R.id.stat_value);
        valueView.setText(value);
        ((TextView) card.findViewById(R.id.stat_detail)).setText(detail);
        if (alert) {
            ((MaterialCardView) card).setCardBackgroundColor(
                    ContextCompat.getColor(requireContext(), R.color.alert_container));
            valueView.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_loss));
        } else {
            ((MaterialCardView) card).setCardBackgroundColor(MaterialColors.getColor(card,
                    com.google.android.material.R.attr.colorSurfaceContainerLow));
            valueView.setTextColor(MaterialColors.getColor(card, com.google.android.material.R.attr.colorOnSurface));
        }
    }

    private void showUpcoming(View root, DashboardStats stats) {
        LinearLayout container = root.findViewById(R.id.upcoming_container);
        container.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        long today = DateFormat.today();
        for (OrderWithCost item : stats.upcoming) {
            View row = inflater.inflate(R.layout.item_upcoming, container, false);
            ((TextView) row.findViewById(R.id.client)).setText(item.order.clientName);
            ((TextView) row.findViewById(R.id.recipe)).setText(
                    getString(R.string.order_recipe_quantity, item.recipeName, item.order.quantity));
            ((TextView) row.findViewById(R.id.date)).setText(OrderDisplay.deliveryLine(requireContext(), item, today));
            OrderDisplay.bindStatusChip((Chip) row.findViewById(R.id.status_chip), item.order.status);
            row.setOnClickListener(v -> startActivity(OrderFormActivity.newIntent(requireContext(), item.order.id)));
            container.addView(row);
        }
        root.findViewById(R.id.upcoming_empty).setVisibility(stats.upcoming.isEmpty() ? View.VISIBLE : View.GONE);
        int more = stats.upcomingCount - stats.upcoming.size();
        TextView moreView = root.findViewById(R.id.upcoming_more);
        moreView.setVisibility(more > 0 ? View.VISIBLE : View.GONE);
        moreView.setText(getResources().getQuantityString(R.plurals.dashboard_upcoming_more, more, more));
    }
}
