package com.agri.market.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entity representing a daily price record.
 * Stored once every 24 hours per crop.
 */
@Entity
@Table(
    name = "daily_crop_prices",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_crop_date", columnNames = {"crop_id", "price_date"})
    }
)
public class DailyCropPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "crop_id", nullable = false)
    private Crop crop;

    @Column(name = "price_date", nullable = false)
    private LocalDate priceDate;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "arrival_tons", nullable = false, precision = 10, scale = 2)
    private BigDecimal arrivalTons;

    public DailyCropPrice() {
    }

    public DailyCropPrice(Crop crop, LocalDate priceDate, BigDecimal price, BigDecimal arrivalTons) {
        this.crop = crop;
        this.priceDate = priceDate;
        this.price = price;
        this.arrivalTons = arrivalTons;
    }

    public Long getId() {
        return id;
    }

    public Crop getCrop() {
        return crop;
    }

    public void setCrop(Crop crop) {
        this.crop = crop;
    }

    public LocalDate getPriceDate() {
        return priceDate;
    }

    public void setPriceDate(LocalDate priceDate) {
        this.priceDate = priceDate;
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
