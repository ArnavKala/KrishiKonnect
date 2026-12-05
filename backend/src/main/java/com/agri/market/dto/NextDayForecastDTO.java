package com.agri.market.dto;

import java.math.BigDecimal;

/**
 * Represents a single future day's price forecast (e.g., Day +1 or Day +2).
 */
public class NextDayForecastDTO {
    private Integer dayOffset;
    private String dateLabel;
    private BigDecimal predictedPrice;
    private BigDecimal predictedMin;
    private BigDecimal predictedMax;
    private Double expectedChangePercent;
    private Double confidencePercent;

    public NextDayForecastDTO() {
    }

    public Integer getDayOffset() {
        return dayOffset;
    }

    public void setDayOffset(Integer dayOffset) {
        this.dayOffset = dayOffset;
    }

    public String getDateLabel() {
        return dateLabel;
    }

    public void setDateLabel(String dateLabel) {
        this.dateLabel = dateLabel;
    }

    public BigDecimal getPredictedPrice() {
        return predictedPrice;
    }

    public void setPredictedPrice(BigDecimal predictedPrice) {
        this.predictedPrice = predictedPrice;
    }

    public BigDecimal getPredictedMin() {
        return predictedMin;
    }

    public void setPredictedMin(BigDecimal predictedMin) {
        this.predictedMin = predictedMin;
    }

    public BigDecimal getPredictedMax() {
        return predictedMax;
    }

    public void setPredictedMax(BigDecimal predictedMax) {
        this.predictedMax = predictedMax;
    }

    public Double getExpectedChangePercent() {
        return expectedChangePercent;
    }

    public void setExpectedChangePercent(Double expectedChangePercent) {
        this.expectedChangePercent = expectedChangePercent;
    }

    public Double getConfidencePercent() {
        return confidencePercent;
    }

    public void setConfidencePercent(Double confidencePercent) {
        this.confidencePercent = confidencePercent;
    }
}
