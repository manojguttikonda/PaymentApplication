package com.banking.payment.repository;

import com.banking.payment.model.PaymentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    List<PaymentRecord> findBySourceAccountIdOrDestinationAccountIdOrderByCreatedTsDesc(Long sourceAccountId, Long destinationAccountId);
    Optional<PaymentRecord> findByRequestId(String requestId);
}
