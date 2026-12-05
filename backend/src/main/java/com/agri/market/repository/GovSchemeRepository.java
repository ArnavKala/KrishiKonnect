package com.agri.market.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.agri.market.entity.GovScheme;

public interface GovSchemeRepository extends JpaRepository<GovScheme, String> {
    // Additional query methods can be added as needed
}
