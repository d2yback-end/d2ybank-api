package com.d2y.bank.features.transactions.transfer.repository;

import com.d2y.bank.features.transactions.transfer.domain.JournalEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {

    List<JournalEntry> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    Page<JournalEntry> findByAccountIdOrderByCreatedAtDesc(UUID accountId, Pageable pageable);
}
