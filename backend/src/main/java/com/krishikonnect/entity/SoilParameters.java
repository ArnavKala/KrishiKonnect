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
 * Soil values extracted from a Soil Health Card.
 * A null value means "not found in the report" - values are never invented.
 */
@Entity
@Table(name = "soil_parameters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SoilParameters {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ph")
    private Double ph;

    /** kg/ha */
    @Column(name = "nitrogen")
    private Double nitrogen;

    /** kg/ha */
    @Column(name = "phosphorus")
    private Double phosphorus;

    /** kg/ha */
    @Column(name = "potassium")
    private Double potassium;

    /** percent */
    @Column(name = "organic_carbon")
    private Double organicCarbon;

    @Column(name = "sulphur")
    private Double sulphur;

    @Column(name = "zinc")
    private Double zinc;

    @Column(name = "iron")
    private Double iron;

    @Column(name = "manganese")
    private Double manganese;

    @Column(name = "copper")
    private Double copper;

    @Column(name = "boron")
    private Double boron;
}
