package com.itheima.shopshop.repository;

import com.itheima.shopshop.model.BrowsingHistory;
import com.itheima.shopshop.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BrowsingHistoryRepository extends JpaRepository<BrowsingHistory, Long> {
    List<BrowsingHistory> findByCustomerOrderByViewedAtDesc(Customer customer);

    @Query("SELECT bh FROM BrowsingHistory bh WHERE bh.customer = :customer ORDER BY bh.viewedAt DESC")
    List<BrowsingHistory> findRecentByCustomer(@Param("customer") Customer customer);

    @Query("SELECT bh FROM BrowsingHistory bh WHERE bh.customer = :customer AND bh.productId = :productId")
    BrowsingHistory findByCustomerAndProductId(@Param("customer") Customer customer, @Param("productId") Long productId);
}