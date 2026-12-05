package com.agri.market.repository;

import com.agri.market.entity.Crop;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for Crop entity.
 * In Node.js, this is like Crop.find(), Crop.findById(), Crop.save().
 * Spring Data JPA creates all the implementation automatically at runtime!
 */
@Repository
public interface CropRepository extends JpaRepository<Crop, String> {
}
