package com.eyagassab.patipro.ui.orders;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;
import com.eyagassab.patipro.data.model.OrderWithCost;
import com.eyagassab.patipro.data.repository.PatisserieRepository;

import java.util.ArrayList;
import java.util.List;

/** ViewModel de la liste des commandes : filtre courant et actions rapides. */
public class OrdersViewModel extends AndroidViewModel {

    /** Filtres proposés par les chips en haut de la liste. */
    public enum Filter {
        ALL, TO_PREPARE, READY, DELIVERED, UNPAID;

        boolean accepts(OrderWithCost item) {
            switch (this) {
                case TO_PREPARE:
                    return item.order.status == OrderStatus.A_PREPARER;
                case READY:
                    return item.order.status == OrderStatus.PRET;
                case DELIVERED:
                    return item.order.status == OrderStatus.LIVRE;
                case UNPAID:
                    return !item.isSettled();
                default:
                    return true;
            }
        }
    }

    private final PatisserieRepository repository;
    private final LiveData<List<OrderWithCost>> allOrders;
    private final MutableLiveData<Filter> filter = new MutableLiveData<>(Filter.ALL);
    private final MediatorLiveData<List<OrderWithCost>> filteredOrders = new MediatorLiveData<>();

    public OrdersViewModel(@NonNull Application application) {
        super(application);
        repository = PatisserieRepository.getInstance(application);
        allOrders = repository.getOrdersWithCost();
        filteredOrders.addSource(allOrders, ignored -> applyFilter());
        filteredOrders.addSource(filter, ignored -> applyFilter());
    }

    /** Toutes les commandes (pour compter les commandes de chaque filtre). */
    public LiveData<List<OrderWithCost>> getAllOrders() {
        return allOrders;
    }

    /** Commandes du filtre courant, triées par date de livraison. */
    public LiveData<List<OrderWithCost>> getFilteredOrders() {
        return filteredOrders;
    }

    public Filter getFilter() {
        return filter.getValue();
    }

    public void setFilter(Filter value) {
        if (value != filter.getValue()) {
            filter.setValue(value);
        }
    }

    /** Nombre de commandes acceptées par {@code value}. */
    public static int count(List<OrderWithCost> orders, Filter value) {
        int count = 0;
        for (OrderWithCost item : orders) {
            if (value.accepts(item)) {
                count++;
            }
        }
        return count;
    }

    private void applyFilter() {
        List<OrderWithCost> orders = allOrders.getValue();
        if (orders == null) {
            return;
        }
        List<OrderWithCost> result = new ArrayList<>();
        for (OrderWithCost item : orders) {
            if (getFilter().accepts(item)) {
                result.add(item);
            }
        }
        filteredOrders.setValue(result);
    }

    /** Passe la commande au statut suivant (À préparer → Prête → Livrée). */
    public void advanceStatus(CustomerOrder order) {
        OrderStatus next = order.status == OrderStatus.A_PREPARER ? OrderStatus.PRET : OrderStatus.LIVRE;
        repository.updateOrderStatus(order.id, next);
    }

    /** Encaisse le reste à payer. */
    public void settle(CustomerOrder order) {
        repository.settleOrder(order.id);
    }

    /** Annule une action rapide en restaurant la commande telle qu'elle était. */
    public void restore(CustomerOrder previousState) {
        repository.saveOrder(previousState, null);
    }
}
