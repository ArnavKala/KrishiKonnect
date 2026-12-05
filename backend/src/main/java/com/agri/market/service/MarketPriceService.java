package com.agri.market.service;

import com.agri.market.dto.CropSummaryDTO;
import com.agri.market.dto.DailyPricePointDTO;
import com.agri.market.dto.NextDayForecastDTO;
import com.agri.market.dto.PricePredictionDTO;
import com.agri.market.entity.Crop;
import com.agri.market.entity.DailyCropPrice;
import com.agri.market.repository.CropRepository;
import com.agri.market.repository.DailyCropPriceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class MarketPriceService {

    @Autowired
    private CropRepository cropRepository;

    @Autowired
    private DailyCropPriceRepository dailyCropPriceRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM dd");
    private static final String ALGORITHM_NAME =
            "Hybrid Statistical Time-Series (OLS Linear Trend + Linearly Weighted Moving Average + Arrival Supply Adjustment)";

    /**
     * Fetch last 7 days of price points for a specific crop, formatted for Recharts.
     */
    public List<DailyPricePointDTO> getWeeklyTrend(String cropId) {
        List<DailyCropPrice> records = dailyCropPriceRepository.findTop7ByCrop_IdOrderByPriceDateDesc(cropId);
        
        // Reverse so chronological order (oldest to newest) flows left-to-right on Recharts
        Collections.reverse(records);

        return records.stream().map(record -> new DailyPricePointDTO(
            record.getPriceDate().format(DATE_FORMATTER),
            record.getPrice(),
            record.getArrivalTons()
        )).toList();
    }

    /**
     * Get all crops with today's price, yesterday's price, change %, and 7-day trend.
     */
    public List<CropSummaryDTO> getAllCropsSummary() {
        List<Crop> crops = cropRepository.findAll();
        List<CropSummaryDTO> summaries = new ArrayList<>();

        for (Crop crop : crops) {
            CropSummaryDTO dto = new CropSummaryDTO();
            dto.setId(crop.getId());
            dto.setNameEn(crop.getNameEn());
            dto.setNameKn(crop.getNameKn());
            dto.setCategory(crop.getCategory());
            dto.setMarketEn(crop.getMarketEn());
            dto.setDistrictEn(crop.getDistrictEn());
            dto.setUnit(crop.getUnit());

            List<DailyCropPrice> recentPrices = dailyCropPriceRepository.findTop7ByCrop_IdOrderByPriceDateDesc(crop.getId());

            if (!recentPrices.isEmpty()) {
                DailyCropPrice todayRecord = recentPrices.get(0);
                dto.setTodayPrice(todayRecord.getPrice());

                if (recentPrices.size() > 1) {
                    DailyCropPrice yesterdayRecord = recentPrices.get(1);
                    dto.setYesterdayPrice(yesterdayRecord.getPrice());

                    // Calculate % change: ((today - yesterday) / yesterday) * 100
                    if (yesterdayRecord.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal diff = todayRecord.getPrice().subtract(yesterdayRecord.getPrice());
                        BigDecimal percentChange = diff.divide(yesterdayRecord.getPrice(), 4, RoundingMode.HALF_UP)
                                .multiply(new BigDecimal(100))
                                .setScale(2, RoundingMode.HALF_UP);
                        dto.setChange(percentChange.doubleValue());
                    }
                } else {
                    dto.setYesterdayPrice(todayRecord.getPrice());
                    dto.setChange(0.0);
                }

                // Min and max over recent days
                BigDecimal min = recentPrices.stream().map(DailyCropPrice::getPrice).min(BigDecimal::compareTo).orElse(todayRecord.getPrice());
                BigDecimal max = recentPrices.stream().map(DailyCropPrice::getPrice).max(BigDecimal::compareTo).orElse(todayRecord.getPrice());
                dto.setMinPrice(min);
                dto.setMaxPrice(max);

                // Format weekly list for Recharts
                List<DailyCropPrice> chronological = new ArrayList<>(recentPrices);
                Collections.reverse(chronological);
                dto.setWeeklyPrices(chronological.stream().map(r -> new DailyPricePointDTO(
                    r.getPriceDate().format(DATE_FORMATTER),
                    r.getPrice(),
                    r.getArrivalTons()
                )).toList());
            }

            dto.setPrediction(predictNextTwoDays(recentPrices));
            summaries.add(dto);
        }

        return summaries;
    }

    /**
     * Predicts today's wholesale crop price from the preceding 7 days of prices and mandi arrivals.
     * Excludes today's recorded price if present ("no peeking").
     */
    public PricePredictionDTO predictTodaysPrice(String cropId) {
        List<DailyCropPrice> recentDesc = dailyCropPriceRepository.findTop8ByCrop_IdOrderByPriceDateDesc(cropId);
        return computePrediction(recentDesc, LocalDate.now());
    }

    /**
     * Predicts the next 2 days (Day +1 and Day +2) from the latest recorded prices (including today).
     */
    public PricePredictionDTO predictNextTwoDays(List<DailyCropPrice> recentDesc) {
        List<DailyCropPrice> history = toChronologicalWindow(recentDesc, null);
        LocalDate anchorDate = history.isEmpty()
                ? LocalDate.now()
                : history.get(history.size() - 1).getPriceDate();
        return forecastFromHistory(history, anchorDate);
    }

    PricePredictionDTO computePrediction(List<DailyCropPrice> recentDesc, LocalDate today) {
        List<DailyCropPrice> history = toChronologicalWindow(recentDesc, today);
        LocalDate anchorDate = today != null ? today.minusDays(1) : LocalDate.now().minusDays(1);
        return forecastFromHistory(history, anchorDate);
    }

    private List<DailyCropPrice> toChronologicalWindow(List<DailyCropPrice> recentDesc, LocalDate excludeDate) {
        if (recentDesc == null || recentDesc.isEmpty()) {
            return Collections.emptyList();
        }
        List<DailyCropPrice> history = new ArrayList<>(recentDesc);
        Collections.reverse(history);
        if (excludeDate != null && history.size() > 1 && excludeDate.equals(history.get(history.size() - 1).getPriceDate())) {
            history.remove(history.size() - 1);
        }
        if (history.size() > 7) {
            history = new ArrayList<>(history.subList(history.size() - 7, history.size()));
        }
        return history;
    }

    private PricePredictionDTO forecastFromHistory(List<DailyCropPrice> history, LocalDate anchorDate) {
        if (history == null || history.isEmpty()) {
            PricePredictionDTO empty = new PricePredictionDTO();
            empty.setPredictedPrice(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            empty.setPredictedMin(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            empty.setPredictedMax(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            empty.setExpectedChangePercent(0.0);
            empty.setConfidencePercent(75.0);
            empty.setTrendSignal("STABLE");
            empty.setAdvisoryKey("STEADY_MARKET");
            empty.setBasisSummary("No historical records available.");
            empty.setDaysAnalyzed(0);
            empty.setAlgorithmName(ALGORITHM_NAME);
            empty.setNextTwoDays(Collections.emptyList());
            return empty;
        }

        int n = history.size();
        if (n == 1) {
            BigDecimal base = history.get(0).getPrice().setScale(2, RoundingMode.HALF_UP);
            NextDayForecastDTO day1 = buildForecastPoint(1, anchorDate.plusDays(1), base.doubleValue(), 0.0, 0.0, 75.0, base.doubleValue());
            NextDayForecastDTO day2 = buildForecastPoint(2, anchorDate.plusDays(2), base.doubleValue(), 0.0, 0.0, 72.0, base.doubleValue());

            PricePredictionDTO single = new PricePredictionDTO();
            single.setPredictedPrice(base);
            single.setPredictedMin(base);
            single.setPredictedMax(base);
            single.setExpectedChangePercent(0.0);
            single.setConfidencePercent(75.0);
            single.setTrendSignal("STABLE");
            single.setAdvisoryKey("STEADY_MARKET");
            single.setBasisSummary("Single historical day baseline (75% confidence).");
            single.setDaysAnalyzed(1);
            single.setAlgorithmName(ALGORITHM_NAME);
            single.setNextTwoDays(List.of(day1, day2));
            return single;
        }

        // Combine 3 Market Signals (OLS trend, WMA momentum, arrival supply adjustment)
        double sumX = 0;
        double sumY = 0;
        double sumXY = 0;
        double sumX2 = 0;
        double weightedSum = 0;
        double weightTotal = 0;
        double arrivalSum = 0;

        for (int i = 0; i < n; i++) {
            double price = history.get(i).getPrice().doubleValue();
            double arrival = history.get(i).getArrivalTons() != null
                    ? history.get(i).getArrivalTons().doubleValue()
                    : 100.0;
            double weight = i + 1;

            sumX += i;
            sumY += price;
            sumXY += i * price;
            sumX2 += i * i;

            weightedSum += weight * price;
            weightTotal += weight;
            arrivalSum += arrival;
        }

        double meanPrice = sumY / n;
        double denom = n * sumX2 - sumX * sumX;
        double slope = denom != 0 ? (n * sumXY - sumX * sumY) / denom : 0.0;
        double intercept = (sumY - slope * sumX) / n;
        double lastHistoricalPrice = history.get(n - 1).getPrice().doubleValue();

        double avgArrival = arrivalSum / n;
        double latestArrival = history.get(n - 1).getArrivalTons() != null
                ? history.get(n - 1).getArrivalTons().doubleValue()
                : avgArrival;
        double supplyAdj = avgArrival > 0 ? ((avgArrival - latestArrival) / avgArrival) * 0.025 : 0.0;
        supplyAdj = Math.max(-0.01, Math.min(0.01, supplyAdj));

        double sqDiffSum = 0;
        for (DailyCropPrice item : history) {
            double diff = item.getPrice().doubleValue() - meanPrice;
            sqDiffSum += diff * diff;
        }
        double stdDev = Math.sqrt(sqDiffSum / n);
        double cv = meanPrice > 0 ? stdDev / meanPrice : 0.0;
        double day1Confidence = Math.max(72.0, Math.min(96.0, 96.0 - 250.0 * cv));

        // Day +1 Forecast
        double trendForecast1 = intercept + slope * n;
        double wma1 = weightedSum / weightTotal;
        double momentumForecast1 = 0.75 * lastHistoricalPrice + 0.25 * wma1 + 0.65 * slope;
        double raw1 = 0.5 * trendForecast1 + 0.5 * momentumForecast1;
        double day1Predicted = clamp(raw1 * (1.0 + supplyAdj), meanPrice * 0.90, meanPrice * 1.10);

        // Day +2 Forecast (multi-step recursive WMA + OLS continuation + damped arrival effect)
        double trendForecast2 = intercept + slope * (n + 1);
        double wma2 = (weightedSum + (n + 1) * day1Predicted) / (weightTotal + (n + 1));
        double momentumForecast2 = 0.75 * day1Predicted + 0.25 * wma2 + 0.65 * slope;
        double raw2 = 0.5 * trendForecast2 + 0.5 * momentumForecast2;
        double day2Predicted = clamp(raw2 * (1.0 + supplyAdj * 0.6), meanPrice * 0.88, meanPrice * 1.12);
        double day2Confidence = Math.max(68.0, day1Confidence - 3.5);

        NextDayForecastDTO day1 = buildForecastPoint(1, anchorDate.plusDays(1), day1Predicted, 0.5 * stdDev,
                lastHistoricalPrice, day1Confidence, day1Predicted);
        NextDayForecastDTO day2 = buildForecastPoint(2, anchorDate.plusDays(2), day2Predicted, 0.707 * stdDev,
                lastHistoricalPrice, day2Confidence, day2Predicted);

        double expectedChangePct = day1.getExpectedChangePercent();
        String trendSignal;
        String advisoryKey;
        if (expectedChangePct > 0.4) {
            trendSignal = "UP";
            advisoryKey = "SELL_FAVORABLE";
        } else if (expectedChangePct < -0.4) {
            trendSignal = "DOWN";
            advisoryKey = "HOLD_IF_POSSIBLE";
        } else {
            trendSignal = "STABLE";
            advisoryKey = "STEADY_MARKET";
        }

        PricePredictionDTO dto = new PricePredictionDTO();
        dto.setPredictedPrice(day1.getPredictedPrice());
        dto.setPredictedMin(day1.getPredictedMin());
        dto.setPredictedMax(day1.getPredictedMax());
        dto.setExpectedChangePercent(expectedChangePct);
        dto.setConfidencePercent(day1.getConfidencePercent());
        dto.setTrendSignal(trendSignal);
        dto.setAdvisoryKey(advisoryKey);
        dto.setBasisSummary(String.format(Locale.US,
                "Next 2 days projected from %d days using OLS linear regression + weighted moving average + %.2f%% mandi arrival adjustment.",
                n, supplyAdj * 100.0));
        dto.setDaysAnalyzed(n);
        dto.setAlgorithmName(ALGORITHM_NAME);
        dto.setNextTwoDays(List.of(day1, day2));
        return dto;
    }

    private NextDayForecastDTO buildForecastPoint(
            int dayOffset,
            LocalDate targetDate,
            double predictedPrice,
            double bandHalfWidth,
            double baselinePrice,
            double confidence,
            double priceForChange) {
        double pctChange = baselinePrice > 0
                ? ((priceForChange - baselinePrice) / baselinePrice) * 100.0
                : 0.0;
        NextDayForecastDTO point = new NextDayForecastDTO();
        point.setDayOffset(dayOffset);
        point.setDateLabel(targetDate.format(DATE_FORMATTER));
        point.setPredictedPrice(BigDecimal.valueOf(predictedPrice).setScale(2, RoundingMode.HALF_UP));
        point.setPredictedMin(BigDecimal.valueOf(Math.max(0.0, predictedPrice - bandHalfWidth)).setScale(2, RoundingMode.HALF_UP));
        point.setPredictedMax(BigDecimal.valueOf(predictedPrice + bandHalfWidth).setScale(2, RoundingMode.HALF_UP));
        point.setExpectedChangePercent(BigDecimal.valueOf(pctChange).setScale(2, RoundingMode.HALF_UP).doubleValue());
        point.setConfidencePercent(BigDecimal.valueOf(confidence).setScale(1, RoundingMode.HALF_UP).doubleValue());
        return point;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Seeds initial 10 Karnataka APMC crops and ensures the last 7 consecutive days exist up to today.
     */
    @Transactional
    public void seedInitialDataIfEmpty() {
        if (cropRepository.count() == 0) {
            System.out.println("--> Seeding Karnataka APMC crop master data into MySQL...");

            // Seed Crops
            Crop rice = new Crop("rice-paddy", "Paddy / Rice (Sona Masuri)", "ಭತ್ತ / ಅಕ್ಕಿ (ಸೋನಾ ಮಸೂರಿ)", "Cereal", "Raichur APMC", "Raichur", "₹ / Quintal");
            Crop ragi = new Crop("ragi", "Ragi (Finger Millet)", "ರಾಗಿ", "Millet", "Mandya APMC", "Mandya", "₹ / Quintal");
            Crop tomato = new Crop("tomato", "Tomato (Hybrid)", "ಟೊಮೇಟೊ", "Vegetable", "Kolar APMC", "Kolar", "₹ / Quintal");
            Crop onion = new Crop("onion", "Onion (Bellary Red)", "ಈರುಳ್ಳಿ", "Vegetable", "Hubballi APMC", "Dharwad", "₹ / Quintal");
            Crop cotton = new Crop("cotton", "Cotton (DCH-32)", "ಹತ್ತಿ", "Commercial", "Ranebennur APMC", "Haveri", "₹ / Quintal");
            Crop maize = new Crop("maize", "Maize (Yellow Corn)", "ಮೆಕ್ಕೆಜೋಳ", "Cereal", "Davanagere APMC", "Davanagere", "₹ / Quintal");
            Crop arecanut = new Crop("arecanut", "Arecanut (Rashi)", "ಅಡಿಕೆ (ರಾಶಿ)", "Commercial", "Shivamogga APMC", "Shivamogga", "₹ / Quintal");
            Crop tur = new Crop("tur-dal", "Tur / Red Gram (Maruti)", "ತೊಗರಿ ಬೇಳೆ", "Pulse", "Kalaburagi APMC", "Kalaburagi", "₹ / Quintal");

            cropRepository.saveAll(List.of(rice, ragi, tomato, onion, cotton, maize, arecanut, tur));
        }

        ensurePast7DaysData();
        System.out.println("--> Verified last 7 consecutive days are populated up to today!");
    }

    /**
     * Guarantees that the last 7 consecutive days (today minus 6 days up to today)
     * exist in the database without any calendar gaps.
     */
    @Transactional
    public void ensurePast7DaysData() {
        LocalDate today = LocalDate.now();
        List<Crop> crops = cropRepository.findAll();
        Random random = new Random();

        for (Crop crop : crops) {
            List<DailyCropPrice> recent = dailyCropPriceRepository.findTop7ByCrop_IdOrderByPriceDateDesc(crop.getId());
            BigDecimal runningPrice = recent.isEmpty() ? getDefaultPriceForCrop(crop.getId()) : recent.get(0).getPrice();

            for (int i = 6; i >= 0; i--) {
                LocalDate targetDate = today.minusDays(i);
                if (!dailyCropPriceRepository.existsByCrop_IdAndPriceDate(crop.getId(), targetDate)) {
                    double change = (random.nextDouble() * 4.0) - 1.8;
                    runningPrice = runningPrice.multiply(BigDecimal.valueOf(1 + (change / 100.0))).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal arrival = BigDecimal.valueOf(80 + random.nextInt(120));
                    dailyCropPriceRepository.save(new DailyCropPrice(crop, targetDate, runningPrice, arrival));
                }
            }
        }
    }

    private BigDecimal getDefaultPriceForCrop(String cropId) {
        return switch (cropId) {
            case "rice-paddy" -> BigDecimal.valueOf(2650);
            case "ragi" -> BigDecimal.valueOf(3420);
            case "tomato" -> BigDecimal.valueOf(2550);
            case "onion" -> BigDecimal.valueOf(2320);
            case "cotton" -> BigDecimal.valueOf(7300);
            case "maize" -> BigDecimal.valueOf(2260);
            case "arecanut" -> BigDecimal.valueOf(48500);
            case "tur-dal" -> BigDecimal.valueOf(10700);
            default -> BigDecimal.valueOf(2500);
        };
    }
}
