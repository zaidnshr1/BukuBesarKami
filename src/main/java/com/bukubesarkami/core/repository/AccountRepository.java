package com.bukubesarkami.core.repository;

import com.bukubesarkami.core.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    boolean existsByAccountCode(String accountCode);

    Optional<Account> findByAccountCode(String accountCode);

    // Akun global (kantor pusat) + akun spesifik proyek
    @Query("SELECT a FROM Account a WHERE a.active = true AND (a.project IS NULL OR a.project.id = :projectId)")
    List<Account> findAvailableForProject(@Param("projectId") UUID projectId);

    List<Account> findAllByActiveTrueAndProjectIsNull();
}