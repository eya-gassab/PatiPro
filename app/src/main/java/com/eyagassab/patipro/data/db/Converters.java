package com.eyagassab.patipro.data.db;

import androidx.room.TypeConverter;

import com.eyagassab.patipro.data.entity.OrderStatus;

/** Convertisseurs Room : le statut de commande est stocké sous forme de texte. */
public final class Converters {

    private Converters() {
    }

    @TypeConverter
    public static String fromStatus(OrderStatus status) {
        return status == null ? OrderStatus.A_PREPARER.name() : status.name();
    }

    @TypeConverter
    public static OrderStatus toStatus(String value) {
        if (value != null) {
            for (OrderStatus status : OrderStatus.values()) {
                if (status.name().equals(value)) {
                    return status;
                }
            }
        }
        return OrderStatus.A_PREPARER;
    }
}
