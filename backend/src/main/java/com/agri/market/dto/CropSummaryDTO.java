package com.agri.market.dto;

import java.math.BigDecimal;
import java.util.List;

public class CropSummaryDTO {
    private String id;
    private String nameEn;
    private String nameKn;
    private String category;
    private String marketEn;
    private String districtEn;
    private String unit;
    private BigDecimal todayPrice;
    private BigDecimal yesterdayPrice;
    private Double change;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private List<DailyPricePointDTO> weeklyPrices;
    private PricePredictionDTO prediction;

    public CropSummaryDTO() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNameEn() {
        return nameEn;
    }

    public void setNameEn(String nameEn) {
        this.nameEn = nameEn;
    }

    public String getNameKn() {
        return nameKn;
    }

    public void setNameKn(String nameKn) {
        this.nameKn = nameKn;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getMarketEn() {
        return marketEn;
    }

    public void setMarketEn(String marketEn) {
        this.marketEn = marketEn;
    }

    public String getDistrictEn() {
        return districtEn;
    }

    public void setDistrictEn(String districtEn) {
        this.districtEn = districtEn;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getTodayPrice() {
        return todayPrice;
    }

    public void setTodayPrice(BigDecimal todayPrice) {
        this.todayPrice = todayPrice;
    }

    public BigDecimal getYesterdayPrice() {
        return yesterdayPrice;
    }

    public void setYesterdayPrice(BigDecimal yesterdayPrice) {
        this.yesterdayPrice = yesterdayPrice;
    }

    public Double getChange() {
        return change;
    }

    public void setChange(Double change) {
        this.change = change;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public List<DailyPricePointDTO> getWeeklyPrices() {
        return weeklyPrices;
    }

    public void setWeeklyPrices(List<DailyPricePointDTO> weeklyPrices) {
        this.weeklyPrices = weeklyPrices;
    }

    public PricePredictionDTO getPrediction() {
        return prediction;
    }

    public void setPrediction(PricePredictionDTO prediction) {
        this.prediction = prediction;
    }
}
