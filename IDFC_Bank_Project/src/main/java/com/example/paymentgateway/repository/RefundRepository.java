package com.example.paymentgateway.repository;

import com.example.paymentgateway.entity.PaymentTransaction;
import com.example.paymentgateway.entity.Refund;
import com.example.paymentgateway.entity.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    Optional<Refund> findByRefundReference(String refundReference);

    List<Refund> findByOriginalTransaction(PaymentTransaction originalTransaction);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0)
            FROM Refund r
            WHERE r.originalTransaction = :transaction
              AND r.status = :status
            """)
    BigDecimal sumRefundedAmount(@Param("transaction") PaymentTransaction transaction,
                                 @Param("status") TransactionStatus status);
}
