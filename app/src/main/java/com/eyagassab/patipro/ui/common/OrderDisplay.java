package com.eyagassab.patipro.ui.common;

import android.content.Context;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.util.DateFormat;
import com.google.android.material.chip.Chip;

/** Affichage commun des commandes : libellé et couleur du statut, date relative. */
public final class OrderDisplay {

    private OrderDisplay() {
    }

    @StringRes
    public static int statusLabel(OrderStatus status) {
        switch (status) {
            case PRET:
                return R.string.status_ready;
            case LIVRE:
                return R.string.status_delivered;
            default:
                return R.string.status_to_prepare;
        }
    }

    /** À préparer = orange, Prête = bleu, Livrée = vert. */
    @ColorRes
    public static int statusColor(OrderStatus status) {
        switch (status) {
            case PRET:
                return R.color.status_ready;
            case LIVRE:
                return R.color.status_delivered;
            default:
                return R.color.status_to_prepare;
        }
    }

    /** Colore une chip de statut ({@code Widget.PatiPro.StatusChip}). */
    public static void bindStatusChip(Chip chip, OrderStatus status) {
        chip.setText(statusLabel(status));
        chip.setChipBackgroundColorResource(statusColor(status));
    }

    /**
     * Date de livraison avec, si utile, sa position par rapport à aujourd'hui :
     * « jeu. 10 déc. · Demain », « lun. 7 déc. · En retard de 2 jours ».
     */
    @NonNull
    public static String deliveryLine(Context context, OrderWithCost item, long todayStart) {
        String date = DateFormat.formatShort(item.order.deliveryDate);
        String relative = relativeDay(context, item, todayStart);
        return relative == null ? date : context.getString(R.string.date_with_relative, date, relative);
    }

    private static String relativeDay(Context context, OrderWithCost item, long todayStart) {
        int days = DateFormat.daysBetween(todayStart, item.order.deliveryDate);
        if (item.isLate(todayStart)) {
            return context.getResources().getQuantityString(R.plurals.date_days_late, -days, -days);
        }
        if (days == 0) {
            return context.getString(R.string.date_today);
        } else if (days == 1) {
            return context.getString(R.string.date_tomorrow);
        } else if (days == -1) {
            return context.getString(R.string.date_yesterday);
        } else if (days > 1) {
            return context.getResources().getQuantityString(R.plurals.date_in_days, days, days);
        }
        return null;
    }
}
