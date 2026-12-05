package com.krishikonnect.repository;

import com.krishikonnect.entity.FarmerUser;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FarmerUserRepository extends JpaRepository<FarmerUser, Long> {

    Optional<FarmerUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}
