package com.eyagassab.patipro.ui.orders;

import android.app.DatePickerDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.widget.DatePicker;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.eyagassab.patipro.util.DateFormat;

import java.util.Calendar;

/**
 * {@link DatePickerDialog} encapsulé dans un DialogFragment pour survivre à la rotation.
 * La date choisie (début de journée) est renvoyée via le Fragment Result API.
 */
public class DatePickerFragment extends DialogFragment implements DatePickerDialog.OnDateSetListener {

    public static final String TAG = "date_picker";
    public static final String REQUEST_KEY = "date_picker_request";
    public static final String RESULT_DATE = "date";
    private static final String ARG_DATE = "initial_date";

    public static DatePickerFragment newInstance(long initialDate) {
        DatePickerFragment fragment = new DatePickerFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_DATE, initialDate);
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(requireArguments().getLong(ARG_DATE, System.currentTimeMillis()));
        return new DatePickerDialog(requireContext(), this, calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
    }

    @Override
    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, dayOfMonth);
        Bundle result = new Bundle();
        result.putLong(RESULT_DATE, DateFormat.startOfDay(calendar.getTimeInMillis()));
        getParentFragmentManager().setFragmentResult(REQUEST_KEY, result);
    }
}
