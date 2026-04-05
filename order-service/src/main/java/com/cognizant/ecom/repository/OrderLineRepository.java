package com.cognizant.ecom.repository;

import com.cognizant.ecom.model.OrderLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderLineRepository extends JpaRepository<OrderLine, Long> {

    /** All lines for a specific order */
    List<OrderLine> findByOrderId(Long orderId);
}
