package com.canteengo.repository;

import com.canteengo.model.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    @Query("SELECT DISTINCT oi FROM OrderItem oi LEFT JOIN FETCH oi.food WHERE oi.order.id = :orderId")
    List<OrderItem> findAllByOrderId(UUID orderId);

    @Query("SELECT DISTINCT oi FROM OrderItem oi LEFT JOIN FETCH oi.food WHERE oi.order.id IN :orderIds")
    List<OrderItem> findAllByOrderIdIn(List<UUID> orderIds);

    boolean existsByOrderIdAndFoodId(UUID orderId, UUID foodId);

    @Query("SELECT oi FROM OrderItem oi WHERE oi.order.id = :orderId AND oi.order.foodcourt.id = :foodcourtId")
    List<OrderItem> findAllByOrderIdAndFoodcourtId(
            @Param("orderId") UUID orderId,
            @Param("foodcourtId") UUID foodcourtId);
}
