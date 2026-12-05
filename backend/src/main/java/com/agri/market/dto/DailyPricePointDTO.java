package com.agri.market.dto;

import java.math.BigDecimal;

/**
 * Data Transfer Object tailored directly for Recharts graphs!
 * Recharts looks for 'date', 'price', and 'arrivalTons'.
 */
public class DailyPricePointDTO {
    private String date; // Formatted date like "Sep 25" or "01 Oct"
    private BigDecimal price;
    private BigDecimal arrivalTons;

    public DailyPricePointDTO() {
    }

    public DailyPricePointDTO(String date, BigDecimal price, BigDecimal arrivalTons) {
        this.date = date;
        this.price = price;
        this.arrivalTons = arrivalTons;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getArrivalTons() {
        return arrivalTons;
    }

    public void setArrivalTons(BigDecimal arrivalTons) {
        this.arrivalTons = arrivalTons;
    }
}
