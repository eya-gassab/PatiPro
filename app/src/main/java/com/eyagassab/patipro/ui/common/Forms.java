package com.eyagassab.patipro.ui.common;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;

import com.eyagassab.patipro.R;
import com.eyagassab.patipro.util.MoneyFormat;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Lecture et validation des champs de formulaire. Les erreurs sont affichées
 * directement sous le champ concerné ({@link TextInputLayout#setError}).
 */
public final class Forms {

    private Forms() {
    }

    /** Texte saisi, sans espaces superflus. */
    @NonNull
    public static String text(TextInputLayout layout) {
        EditText editText = layout.getEditText();
        return editText == null ? "" : editText.getText().toString().trim();
    }

    public static void setText(TextInputLayout layout, CharSequence text) {
        EditText editText = layout.getEditText();
        if (editText != null) {
            editText.setText(text);
        }
    }

    /** Texte obligatoire ; {@code null} (et erreur affichée) s'il est vide. */
    public static String readRequired(TextInputLayout layout) {
        String value = text(layout);
        if (value.isEmpty()) {
            layout.setError(layout.getContext().getString(R.string.error_required));
            return null;
        }
        layout.setError(null);
        return value;
    }

    /** Nombre obligatoire strictement positif ; {@link Double#NaN} (et erreur affichée) sinon. */
    public static double readPositive(TextInputLayout layout) {
        double value = readNumber(layout, false);
        if (!Double.isNaN(value) && value <= 0) {
            layout.setError(layout.getContext().getString(R.string.error_positive));
            return Double.NaN;
        }
        return value;
    }

    /** Nombre positif ou nul, vide = 0 ; {@link Double#NaN} (et erreur affichée) sinon. */
    public static double readNonNegative(TextInputLayout layout) {
        double value = readNumber(layout, true);
        if (!Double.isNaN(value) && value < 0) {
            layout.setError(layout.getContext().getString(R.string.error_not_negative));
            return Double.NaN;
        }
        return value;
    }

    private static double readNumber(TextInputLayout layout, boolean emptyAsZero) {
        String text = text(layout);
        if (text.isEmpty()) {
            if (emptyAsZero) {
                layout.setError(null);
                return 0;
            }
            layout.setError(layout.getContext().getString(R.string.error_required));
            return Double.NaN;
        }
        double value = MoneyFormat.parse(text);
        layout.setError(Double.isNaN(value)
                ? layout.getContext().getString(R.string.error_invalid_number) : null);
        return value;
    }

    /** Efface l'erreur d'un champ dès que l'utilisatrice le modifie. */
    public static void clearErrorOnEdit(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            EditText editText = layout.getEditText();
            if (editText != null) {
                editText.addTextChangedListener(afterChange(() -> layout.setError(null)));
            }
        }
    }

    /** {@link TextWatcher} qui exécute {@code action} après chaque modification du texte. */
    public static TextWatcher afterChange(Runnable action) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                action.run();
            }
        };
    }
}
