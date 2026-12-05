package com.agri.market.controller;

import com.agri.market.dto.CropSummaryDTO;
import com.agri.market.dto.DailyPricePointDTO;
import com.agri.market.dto.PricePredictionDTO;
import com.agri.market.scheduler.MarketPriceScheduler;
import com.agri.market.service.MarketPriceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST CONTROLLER
 * 
 * In Express/Node.js, this is like:
 * app.get('/api/prices/trend/:cropId', (req, res) => { ... })
 * 
 * In Spring Boot, we use @RestController and @GetMapping.
 * @CrossOrigin allows your Vite React application (http://localhost:5173) to call this API without CORS errors!
 */
@RestController
@RequestMapping("/api/prices")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class MarketPriceController {

    @Autowired
    private MarketPriceService marketPriceService;

    @Autowired
    private MarketPriceScheduler marketPriceScheduler;

    /**
     * Endpoint 1: Get all crops with today's price and 7-day trend.
     * GET http://localhost:8080/api/prices/crops
     */
    @GetMapping("/crops")
    public ResponseEntity<List<CropSummaryDTO>> getAllCrops() {
        return ResponseEntity.ok(marketPriceService.getAllCropsSummary());
    }

    /**
     * Endpoint 2: Get last 7 days directly for Recharts graph for a specific crop.
     * GET http://localhost:8080/api/prices/trend/rice-paddy
     */
    @GetMapping("/trend/{cropId}")
    public ResponseEntity<List<DailyPricePointDTO>> getWeeklyTrend(@PathVariable String cropId) {
        return ResponseEntity.ok(marketPriceService.getWeeklyTrend(cropId));
    }

    /**
     * Endpoint 2b: Predict today's price for a specific crop from its preceding 7 days.
     * GET http://localhost:8080/api/prices/predict/rice-paddy
     */
    @GetMapping("/predict/{cropId}")
    public ResponseEntity<PricePredictionDTO> getTodaysPrediction(@PathVariable String cropId) {
        return ResponseEntity.ok(marketPriceService.predictTodaysPrice(cropId));
    }

    /**
     * Endpoint 3: Trigger the 24-hour sync immediately on-demand.
     * Perfect for testing or showing the evaluator during project presentation!
     * POST http://localhost:8080/api/prices/sync-now
     */
    @PostMapping("/sync-now")
    public ResponseEntity<Map<String, Object>> triggerSyncNow() {
        int count = marketPriceScheduler.syncDailyPricesForToday();
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "24-Hour sync process executed successfully.");
        response.put("newRecordsCreated", count);
        return ResponseEntity.ok(response);
    }
}
