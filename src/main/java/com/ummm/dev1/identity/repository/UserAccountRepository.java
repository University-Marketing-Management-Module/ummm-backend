package com.ummm.dev1.identity.repository;

import com.ummm.dev1.identity.entity.UserAccount;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    Page<UserAccount> findByUserType(String userType, Pageable pageable);

    /** How many enabled staff accounts hold an enabled ADMIN role. Used to protect the last administrator. */
    @Query("select count(distinct u) from UserAccount u join u.roles r "
            + "where u.userType = 'STAFF' and u.enabled = true and r.code = 'ADMIN' and r.enabled = true")
    long countEnabledAdmins();
}