package com.ummm.dev5.registration.repository;

import com.ummm.dev5.registration.entity.Registration;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    Optional<Registration> findByApplicationId(Long applicationId);
}