package com.agri.market.entity;

import jakarta.persistence.*;

/**
 * Entity representing a Crop.
 * In Node/Mongoose, this is equivalent to new mongoose.Schema({ ... })
 * In JPA/Spring Boot, each instance corresponds to a row in the 'crops' table.
 */
@Entity
@Table(name = "crops")
public class Crop {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "name_en", nullable = false, length = 100)
    private String nameEn;

    @Column(name = "name_kn", nullable = false, length = 100)
    private String nameKn;

    @Column(name = "category", nullable = false, length = 50)
    private String category;

    @Column(name = "market_en", nullable = false, length = 100)
    private String marketEn;

    @Column(name = "district_en", nullable = false, length = 100)
    private String districtEn;

    @Column(name = "unit", length = 30)
    private String unit = "₹ / Quintal";

    public Crop() {
    }

    public Crop(String id, String nameEn, String nameKn, String category, String marketEn, String districtEn, String unit) {
        this.id = id;
        this.nameEn = nameEn;
        this.nameKn = nameKn;
        this.category = category;
        this.marketEn = marketEn;
        this.districtEn = districtEn;
        this.unit = unit;
    }

    // Getters and Setters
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
}
