package com.krishikonnect.repository;

import com.krishikonnect.entity.SoilReport;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SoilReportRepository extends JpaRepository<SoilReport, Long> {

    List<SoilReport> findTop20ByOrderByCreatedAtDesc();
}
