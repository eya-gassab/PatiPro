package com.eyagassab.patipro.ui.common;

import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Filter;

import androidx.annotation.NonNull;

import com.eyagassab.patipro.R;

import java.util.List;

/**
 * Adaptateur de menu déroulant (ExposedDropdownMenu) qui affiche toujours toutes les options.
 * L'adaptateur standard filtre les options d'après le texte affiché : après une rotation,
 * il n'en proposerait plus qu'une seule.
 */
public class NoFilterArrayAdapter<T> extends ArrayAdapter<T> {

    private final List<T> items;

    public NoFilterArrayAdapter(@NonNull Context context, @NonNull List<T> items) {
        super(context, R.layout.item_dropdown, items);
        this.items = items;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = items;
                results.count = items.size();
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }
        };
    }
}
