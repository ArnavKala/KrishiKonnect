package com.agri.market.scheduler;

import com.agri.market.entity.Crop;
import com.agri.market.entity.DailyCropPrice;
import com.agri.market.repository.CropRepository;
import com.agri.market.repository.DailyCropPriceRepository;
import com.agri.market.service.MarketPriceService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * 24-HOUR AUTOMATION SCHEDULER
 * 
 * In Node.js, you would use:
 * cron.schedule('0 0 6 * * *', () => { ... });
 * 
 * In Spring Boot, we annotate with @Scheduled(cron = "...").
 * This job executes automatically once every 24 hours (every morning at 6:00 AM).
 */
@Component
public class MarketPriceScheduler {

    @Autowired
    private MarketPriceService marketPriceService;

    @Autowired
    private CropRepository cropRepository;

    @Autowired
    private DailyCropPriceRepository dailyCropPriceRepository;

    private final Random random = new Random();

    /**
     * Seed initial sample data into MySQL on startup if the database is currently empty.
     */
    @PostConstruct
    public void initOnStartup() {
        marketPriceService.seedInitialDataIfEmpty();
    }

    /**
     * RUNS ONCE EVERY 24 HOURS (At 06:00 AM every day)
     * Cron expression format: (second, minute, hour, day-of-month, month, day-of-week)
     * "0 0 6 * * ?" = 06:00:00 AM every single day.
     */
    @Scheduled(cron = "0 0 6 * * ?")
    public void scheduledDailyPriceUpdate() {
        System.out.println(">>> [24-Hour Job Triggered]: Executing daily APMC price sync at " + LocalDate.now());
        syncDailyPricesForToday();
    }

    /**
     * Logic to record today's daily prices for each crop.
     * Can also be called on-demand via an API endpoint for demo / testing.
     */
    public int syncDailyPricesForToday() {
        LocalDate today = LocalDate.now();
        List<Crop> crops = cropRepository.findAll();
        int recordsCreated = 0;

        for (Crop crop : crops) {
            // Check if today's price is already recorded to avoid duplicates
            if (dailyCropPriceRepository.existsByCrop_IdAndPriceDate(crop.getId(), today)) {
                System.out.println("  - Price already recorded for " + crop.getNameEn() + " on " + today);
                continue;
            }

            // Get the most recent price to simulate realistic daily market fluctuation (+/- 2.5%)
            List<DailyCropPrice> recent = dailyCropPriceRepository.findTop7ByCrop_IdOrderByPriceDateDesc(crop.getId());
            BigDecimal basePrice = recent.isEmpty() ? BigDecimal.valueOf(2500) : recent.get(0).getPrice();

            // Fluctuate price by -2% to +2.5%
            double percentageChange = (random.nextDouble() * 4.5) - 2.0; 
            BigDecimal factor = BigDecimal.valueOf(1 + (percentageChange / 100.0));
            BigDecimal newPrice = basePrice.multiply(factor).setScale(2, RoundingMode.HALF_UP);

            // Fluctuate arrival tons
            BigDecimal arrivalTons = BigDecimal.valueOf(80 + random.nextInt(120));

            DailyCropPrice newDailyRecord = new DailyCropPrice(crop, today, newPrice, arrivalTons);
            dailyCropPriceRepository.save(newDailyRecord);
            recordsCreated++;

            System.out.println("  + Saved new 24h price for " + crop.getNameEn() + ": ₹" + newPrice + " (" + arrivalTons + " tons)");
        }

        return recordsCreated;
    }
}
