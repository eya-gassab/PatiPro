package com.eyagassab.patipro.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.eyagassab.patipro.data.entity.CustomerOrder;
import com.eyagassab.patipro.data.entity.OrderStatus;

import java.util.List;

/** Accès aux commandes. */
@Dao
public interface OrderDao {

    @Insert
    long insert(CustomerOrder order);

    @Update
    void update(CustomerOrder order);

    @Delete
    void delete(CustomerOrder order);

    /** Toutes les commandes, triées par date de livraison. */
    @Query("SELECT * FROM orders ORDER BY deliveryDate, createdAt")
    LiveData<List<CustomerOrder>> getAll();

    @Query("SELECT * FROM orders WHERE id = :id")
    LiveData<CustomerOrder> getById(long id);

    @Query("UPDATE orders SET status = :status WHERE id = :orderId")
    void updateStatus(long orderId, OrderStatus status);

    /** Encaisse le reste : le montant payé devient égal au prix de vente. */
    @Query("UPDATE orders SET amountPaid = salePrice WHERE id = :orderId")
    void settle(long orderId);
}
