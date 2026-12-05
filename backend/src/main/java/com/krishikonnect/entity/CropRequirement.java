package com.krishikonnect.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Prototype crop requirement. Values are SAMPLE/DEMO values, not validated agronomic data.
 * Nutrient requirements are the "desirable available level" in kg/ha.
 */
@Entity
@Table(name = "crop_requirements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CropRequirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "crop_name", nullable = false, unique = true, length = 100)
    private String cropName;

    @Column(name = "min_ph")
    private Double minPh;

    @Column(name = "max_ph")
    private Double maxPh;

    @Column(name = "nitrogen_requirement")
    private Double nitrogenRequirement;

    @Column(name = "phosphorus_requirement")
    private Double phosphorusRequirement;

    @Column(name = "potassium_requirement")
    private Double potassiumRequirement;
}
