package com.eyagassab.patipro.ui.dashboard;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.eyagassab.patipro.data.repository.PatisserieRepository;
import com.eyagassab.patipro.domain.DashboardStats;
import com.eyagassab.patipro.util.DateFormat;

/** ViewModel du tableau de bord : statistiques recalculées à chaque changement de données. */
public class DashboardViewModel extends AndroidViewModel {

    private final LiveData<DashboardStats> stats;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        stats = Transformations.map(PatisserieRepository.getInstance(application).getOrdersWithCost(),
                orders -> DashboardStats.compute(orders, DateFormat.today()));
    }

    public LiveData<DashboardStats> getStats() {
        return stats;
    }
}
