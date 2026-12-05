package com.agri.market.repository;

import com.agri.market.entity.DailyCropPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository interface for DailyCropPrice entity.
 * Handles the "last 7 days" and "last 8 days (for no-peeking prediction)" queries.
 */
@Repository
public interface DailyCropPriceRepository extends JpaRepository<DailyCropPrice, Long> {

    /**
     * Query the most recent 7 days of price data for a specific crop.
     */
    List<DailyCropPrice> findTop7ByCrop_IdOrderByPriceDateDesc(String cropId);

    /**
     * Query up to 8 most recent days so today's recorded price can be excluded
     * when predicting today's price strictly from the 7 preceding days.
     */
    List<DailyCropPrice> findTop8ByCrop_IdOrderByPriceDateDesc(String cropId);

    /**
     * Check if a price has already been saved for this crop today.
     * Prevents duplicate entries when the 24-hour job runs.
     */
    boolean existsByCrop_IdAndPriceDate(String cropId, LocalDate priceDate);
}
