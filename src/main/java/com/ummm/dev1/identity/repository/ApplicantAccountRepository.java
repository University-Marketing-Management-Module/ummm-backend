package com.ummm.dev1.identity.repository;

import com.ummm.dev1.identity.entity.ApplicantAccount;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicantAccountRepository extends JpaRepository<ApplicantAccount, Long> {
    Optional<ApplicantAccount> findByRefNo(String refNo);
}