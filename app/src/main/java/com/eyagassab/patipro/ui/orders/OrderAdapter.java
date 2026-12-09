package com.eyagassab.patipro.ui.orders;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.ui.common.OrderDisplay;
import com.eyagassab.patipro.util.DateFormat;
import com.eyagassab.patipro.util.MoneyFormat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.color.MaterialColors;

/**
 * Cartes des commandes : cliente, gâteau, date, prix, reste à payer, statut,
 * badge « Vente à perte » et actions rapides.
 */
public class OrderAdapter extends ListAdapter<OrderWithCost, OrderAdapter.ViewHolder> {

    /** Actions déclenchées depuis une carte. */
    public interface Listener {
        void onOrderClick(CustomerOrder order);

        /** « Marquer prête » ou « Marquer livrée ». */
        void onAdvanceStatus(CustomerOrder order);

        /** « Encaisser le reste ». */
        void onSettle(OrderWithCost item);
    }

    private final Listener listener;

    public OrderAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrderWithCost item = getItem(position);
        CustomerOrder order = item.order;
        Context context = holder.itemView.getContext();
        long today = DateFormat.today();

        holder.client.setText(order.clientName);
        OrderDisplay.bindStatusChip(holder.statusChip, order.status);
        holder.recipe.setText(context.getString(R.string.order_recipe_quantity, item.recipeName, order.quantity));
        holder.date.setText(OrderDisplay.deliveryLine(context, item, today));
        int dateColor = item.isLate(today)
                ? ContextCompat.getColor(context, R.color.status_loss)
                : MaterialColors.getColor(holder.date, com.google.android.material.R.attr.colorOnSurfaceVariant);
        holder.date.setTextColor(dateColor);
        holder.price.setText(MoneyFormat.format(order.salePrice));

        if (item.isSettled()) {
            holder.remaining.setText(R.string.order_settled);
            holder.remaining.setTextColor(ContextCompat.getColor(context, R.color.status_delivered));
        } else {
            holder.remaining.setText(context.getString(R.string.order_remaining, MoneyFormat.format(item.remainingToPay)));
            holder.remaining.setTextColor(ContextCompat.getColor(context, R.color.status_to_prepare));
        }

        holder.lossChip.setVisibility(item.loss ? View.VISIBLE : View.GONE);
        holder.lossChip.setText(context.getString(R.string.loss_badge_amount, MoneyFormat.format(item.profit)));

        boolean canAdvance = order.status != OrderStatus.LIVRE;
        holder.statusButton.setVisibility(canAdvance ? View.VISIBLE : View.GONE);
        holder.statusButton.setText(order.status == OrderStatus.A_PREPARER
                ? R.string.action_mark_ready : R.string.action_mark_delivered);
        holder.settleButton.setVisibility(item.isSettled() ? View.GONE : View.VISIBLE);
        holder.actions.setVisibility(canAdvance || !item.isSettled() ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
        holder.statusButton.setOnClickListener(v -> listener.onAdvanceStatus(order));
        holder.settleButton.setOnClickListener(v -> listener.onSettle(item));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView client;
        final Chip statusChip;
        final TextView recipe;
        final TextView date;
        final TextView price;
        final TextView remaining;
        final Chip lossChip;
        final View actions;
        final MaterialButton settleButton;
        final MaterialButton statusButton;

        ViewHolder(View itemView) {
            super(itemView);
            client = itemView.findViewById(R.id.client);
            statusChip = itemView.findViewById(R.id.status_chip);
            recipe = itemView.findViewById(R.id.recipe);
            date = itemView.findViewById(R.id.date);
            price = itemView.findViewById(R.id.price);
            remaining = itemView.findViewById(R.id.remaining);
            lossChip = itemView.findViewById(R.id.loss_chip);
            actions = itemView.findViewById(R.id.actions);
            settleButton = itemView.findViewById(R.id.settle_button);
            statusButton = itemView.findViewById(R.id.status_button);
        }
    }

    private static final DiffUtil.ItemCallback<OrderWithCost> DIFF = new DiffUtil.ItemCallback<OrderWithCost>() {
        @Override
        public boolean areItemsTheSame(@NonNull OrderWithCost oldItem, @NonNull OrderWithCost newItem) {
            return oldItem.order.id == newItem.order.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull OrderWithCost oldItem, @NonNull OrderWithCost newItem) {
            return oldItem.sameContentAs(newItem);
        }
    };
}
