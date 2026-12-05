package com.krishikonnect.repository;

import com.krishikonnect.entity.Recommendation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {

    List<Recommendation> findBySoilReportIdOrderByScoreDesc(Long soilReportId);
}
