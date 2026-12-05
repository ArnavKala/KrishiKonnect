package com.krishikonnect.repository;

import com.krishikonnect.entity.CropRequirement;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CropRequirementRepository extends JpaRepository<CropRequirement, Long> {

    Optional<CropRequirement> findByCropNameIgnoreCase(String cropName);
}
