package com.caohieu.rookbooks.repository;

import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserOrderByCreatedAtDesc(User user);

    Page<Order> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    int countByUser(User user);

    Page<Order> findByStatus(String status, Pageable pageable);

    List<Order> findTop10ByOrderByCreatedAtDesc();

    @Query("SELECT SUM(o.totalPrice) FROM Order o where  o.status = 'DELIVERING'")
    BigDecimal sumTotalPrice();

    Optional<Order> findByVnpTxnRef(String vnpTxnRef);

    @Query("SELECT o FROM Order o WHERE o.createdAt >= :startDate AND o.createdAt <= :endDate AND o.status IN :statuses")
    List<Order> findByCreatedAtBetweenAndStatusIn(java.util.Date startDate, java.util.Date endDate, List<String> statuses);

    @Query("SELECT o.user.fullName, SUM(o.totalPrice) FROM Order o WHERE MONTH(o.createdAt) = :month AND YEAR(o.createdAt) = :year AND o.status IN ('DELIVERED', 'DELIVERING') GROUP BY o.user.id, o.user.fullName ORDER BY SUM(o.totalPrice) DESC")
    List<Object[]> findTopUsersByMonth(int month, int year, org.springframework.data.domain.Pageable pageable);
}
