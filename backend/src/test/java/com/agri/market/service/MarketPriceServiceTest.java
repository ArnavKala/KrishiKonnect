package com.agri.market.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.agri.market.dto.PricePredictionDTO;
import com.agri.market.entity.Crop;
import com.agri.market.entity.DailyCropPrice;
import com.agri.market.repository.CropRepository;
import com.agri.market.repository.DailyCropPriceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MarketPriceServiceTest {

    private DailyCropPriceRepository priceRepository;
    private MarketPriceService service;

    @BeforeEach
    void setUp() {
        priceRepository = mock(DailyCropPriceRepository.class);
        CropRepository cropRepository = mock(CropRepository.class);
        service = new MarketPriceService();
        ReflectionTestUtils.setField(service, "dailyCropPriceRepository", priceRepository);
        ReflectionTestUtils.setField(service, "cropRepository", cropRepository);
    }

    @Test
    void excludesTodaysPriceAndAnalyzesSevenPrecedingDays() {
        Crop crop = new Crop("rice-paddy", "Paddy", "ಭತ್ತ", "Cereal", "Raichur APMC", "Raichur", "₹ / Quintal");
        LocalDate today = LocalDate.now();

        // 8 records: today (an extreme spike that must be ignored) + 7 steadily rising preceding days
        List<DailyCropPrice> desc = new ArrayList<>();
        desc.add(new DailyCropPrice(crop, today, BigDecimal.valueOf(9999.00), BigDecimal.valueOf(100)));
        for (int daysAgo = 1; daysAgo <= 7; daysAgo++) {
            double price = 2500.0 + (7 - daysAgo) * 40.0; // 2500 -> 2740 upward trend
            desc.add(new DailyCropPrice(crop, today.minusDays(daysAgo), BigDecimal.valueOf(price), BigDecimal.valueOf(120)));
        }

        when(priceRepository.findTop8ByCrop_IdOrderByPriceDateDesc("rice-paddy")).thenReturn(desc);

        PricePredictionDTO prediction = service.predictTodaysPrice("rice-paddy");

        assertThat(prediction.getDaysAnalyzed()).isEqualTo(7);
        assertThat(prediction.getPredictedPrice().doubleValue()).isBetween(2500.0, 2900.0);
        assertThat(prediction.getTrendSignal()).isEqualTo("UP");
        assertThat(prediction.getAdvisoryKey()).isEqualTo("SELL_FAVORABLE");
        assertThat(prediction.getConfidencePercent()).isBetween(72.0, 96.0);
        assertThat(prediction.getPredictedMin()).isLessThanOrEqualTo(prediction.getPredictedPrice());
        assertThat(prediction.getPredictedMax()).isGreaterThanOrEqualTo(prediction.getPredictedPrice());
    }

    @Test
    void singleHistoricalDayReturnsBaselineWith75Confidence() {
        Crop crop = new Crop("ragi", "Ragi", "ರಾಗಿ", "Millet", "Mandya APMC", "Mandya", "₹ / Quintal");
        LocalDate yesterday = LocalDate.now().minusDays(1);
        List<DailyCropPrice> desc = List.of(
                new DailyCropPrice(crop, yesterday, BigDecimal.valueOf(3420.00), BigDecimal.valueOf(90)));

        when(priceRepository.findTop8ByCrop_IdOrderByPriceDateDesc("ragi")).thenReturn(desc);

        PricePredictionDTO prediction = service.predictTodaysPrice("ragi");

        assertThat(prediction.getDaysAnalyzed()).isEqualTo(1);
        assertThat(prediction.getPredictedPrice()).isEqualByComparingTo("3420.00");
        assertThat(prediction.getConfidencePercent()).isEqualTo(75.0);
        assertThat(prediction.getTrendSignal()).isEqualTo("STABLE");
        assertThat(prediction.getAdvisoryKey()).isEqualTo("STEADY_MARKET");
    }

    @Test
    void downwardTrendProducesHoldIfPossibleAdvisory() {
        Crop crop = new Crop("tomato", "Tomato", "ಟೊಮೇಟೊ", "Vegetable", "Kolar APMC", "Kolar", "₹ / Quintal");
        LocalDate today = LocalDate.now();
        List<DailyCropPrice> desc = new ArrayList<>();
        for (int daysAgo = 1; daysAgo <= 7; daysAgo++) {
            double price = 3000.0 - (7 - daysAgo) * 80.0; // 3000 -> 2520 downward trend
            double arrival = daysAgo == 1 ? 220.0 : 100.0; // high latest arrival adds downward pressure
            desc.add(new DailyCropPrice(crop, today.minusDays(daysAgo), BigDecimal.valueOf(price), BigDecimal.valueOf(arrival)));
        }

        when(priceRepository.findTop8ByCrop_IdOrderByPriceDateDesc("tomato")).thenReturn(desc);

        PricePredictionDTO prediction = service.predictTodaysPrice("tomato");

        assertThat(prediction.getDaysAnalyzed()).isEqualTo(7);
        assertThat(prediction.getTrendSignal()).isEqualTo("DOWN");
        assertThat(prediction.getAdvisoryKey()).isEqualTo("HOLD_IF_POSSIBLE");
        assertThat(prediction.getExpectedChangePercent()).isLessThan(-0.4);
    }

    @Test
    void emptyHistoryReturnsSafeZeroPrediction() {
        when(priceRepository.findTop8ByCrop_IdOrderByPriceDateDesc("unknown")).thenReturn(Collections.emptyList());

        PricePredictionDTO prediction = service.predictTodaysPrice("unknown");

        assertThat(prediction.getDaysAnalyzed()).isEqualTo(0);
        assertThat(prediction.getPredictedPrice()).isEqualByComparingTo("0.00");
        assertThat(prediction.getTrendSignal()).isEqualTo("STABLE");
    }

    @Test
    void predictNextTwoDaysProducesDay1AndDay2Horizons() {
        Crop crop = new Crop("tomato", "Tomato", "ಟೊಮೇಟೊ", "Vegetable", "Kolar APMC", "Kolar", "₹ / Quintal");
        LocalDate today = LocalDate.now();
        List<DailyCropPrice> desc = new ArrayList<>();
        for (int daysAgo = 0; daysAgo <= 6; daysAgo++) {
            double price = 2300.0 + (6 - daysAgo) * 50.0; // steady upward trend through today
            desc.add(new DailyCropPrice(crop, today.minusDays(daysAgo), BigDecimal.valueOf(price), BigDecimal.valueOf(110)));
        }

        PricePredictionDTO forecast = service.predictNextTwoDays(desc);

        assertThat(forecast.getDaysAnalyzed()).isEqualTo(7);
        assertThat(forecast.getNextTwoDays()).hasSize(2);
        assertThat(forecast.getNextTwoDays().get(0).getDayOffset()).isEqualTo(1);
        assertThat(forecast.getNextTwoDays().get(1).getDayOffset()).isEqualTo(2);
        assertThat(forecast.getNextTwoDays().get(1).getPredictedPrice())
                .isGreaterThan(forecast.getNextTwoDays().get(0).getPredictedPrice());
        assertThat(forecast.getNextTwoDays().get(1).getConfidencePercent())
                .isLessThanOrEqualTo(forecast.getNextTwoDays().get(0).getConfidencePercent());
        assertThat(forecast.getAlgorithmName()).contains("OLS Linear Trend");
    }
}
