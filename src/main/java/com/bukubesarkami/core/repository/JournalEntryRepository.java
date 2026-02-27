package com.bukubesarkami.core.repository;

import com.bukubesarkami.core.entity.JournalEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {

    Page<JournalEntry> findAllByProjectId(UUID projectId, Pageable pageable);

    Optional<JournalEntry> findByEntryNumber(String entryNumber);

    boolean existsByEntryNumber(String entryNumber);

    Page<JournalEntry> findAllByProjectIdAndEntryDateBetween(
            UUID projectId, LocalDate startDate, LocalDate endDate, Pageable pageable
    );

    // Total pengeluaran (debit pada akun expense) per proyek
    @Query("""
        SELECT COALESCE(SUM(jl.debitAmount), 0)
        FROM JournalLine jl
        JOIN jl.journalEntry je
        WHERE je.project.id = :projectId
          AND je.status = 'POSTED'
          AND jl.account.accountType = 'EXPENSE'
        """)
    BigDecimal sumExpenseByProject(@Param("projectId") UUID projectId);

    // Total pendapatan (credit pada akun revenue) per proyek
    @Query("""
        SELECT COALESCE(SUM(jl.creditAmount), 0)
        FROM JournalLine jl
        JOIN jl.journalEntry je
        WHERE je.project.id = :projectId
          AND je.status = 'POSTED'
          AND jl.account.accountType = 'REVENUE'
        """)
    BigDecimal sumRevenueByProject(@Param("projectId") UUID projectId);

    Page<JournalEntry> findAll(Pageable pageable);
}