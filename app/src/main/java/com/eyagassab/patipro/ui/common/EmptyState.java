package com.eyagassab.patipro.ui.common;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.eyagassab.patipro.R;
import com.google.android.material.button.MaterialButton;

/** Configure la vue d'état vide incluse depuis {@code view_empty_state.xml}. */
public final class EmptyState {

    private EmptyState() {
    }

    public static void bind(View emptyState, @DrawableRes int icon, @StringRes int text,
                            @StringRes int action, View.OnClickListener onAction) {
        ((ImageView) emptyState.findViewById(R.id.empty_icon)).setImageResource(icon);
        ((TextView) emptyState.findViewById(R.id.empty_text)).setText(text);
        MaterialButton button = emptyState.findViewById(R.id.empty_action);
        button.setText(action);
        button.setOnClickListener(onAction);
    }

    /** Change le texte de l'état vide et affiche ou masque son bouton d'action. */
    public static void setMessage(View emptyState, @StringRes int text, boolean showAction) {
        ((TextView) emptyState.findViewById(R.id.empty_text)).setText(text);
        emptyState.findViewById(R.id.empty_action).setVisibility(showAction ? View.VISIBLE : View.GONE);
    }
}
