package com.agri.market.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Table;

@Entity
@Table(name = "gov_scheme")
public class GovScheme {
    @Id
    @Column(name = "scheme_code", nullable = false, length = 128)
    private String schemeCode;

    @Column(length = 512)
    private String title;
    private String level; // Central/State
    private String category;
    @Column(name = "short_summary", length = 1024)
    private String shortSummary;
    @Column(name = "benefit_amount", length = 512)
    private String benefitAmount;
    @Column(name = "apply_url", length = 512)
    private String applyUrl;
    @Column(name = "deadline_text", length = 512)
    private String deadlineText;
    @Column(name = "allowed_states", length = 1024)
    private String allowedStates;
    @Column(name = "min_land_acres")
    private Double minLandAcres;
    @Column(name = "land_ownership", length = 256)
    private String landOwnership;
    @Column(name = "social_categories", length = 1024)
    private String socialCategories;
    @Column(name = "crop_categories", length = 1024)
    private String cropCategories;
    @Column(name = "irrigation_types", length = 1024)
    private String irrigationTypes;
    @Column(name = "max_income")
    private Double maxIncome;
    @Column(name = "women_priority")
    private Boolean womenPriority;
    @Column(name = "required_documents", length = 1024)
    private String requiredDocuments;
    @Column(name = "application_steps", length = 2048)
    private String applicationSteps;
    @Column(name = "full_eligibility_text", length = 4096)
    private String fullEligibilityText;

    // ----- Getters & Setters -----
    public String getSchemeCode() { return schemeCode; }
    public void setSchemeCode(String schemeCode) { this.schemeCode = schemeCode; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getShortSummary() { return shortSummary; }
    public void setShortSummary(String shortSummary) { this.shortSummary = shortSummary; }
    public String getBenefitAmount() { return benefitAmount; }
    public void setBenefitAmount(String benefitAmount) { this.benefitAmount = benefitAmount; }
    public String getApplyUrl() { return applyUrl; }
    public void setApplyUrl(String applyUrl) { this.applyUrl = applyUrl; }
    public String getDeadlineText() { return deadlineText; }
    public void setDeadlineText(String deadlineText) { this.deadlineText = deadlineText; }
    public String getAllowedStates() { return allowedStates; }
    public void setAllowedStates(String allowedStates) { this.allowedStates = allowedStates; }
    public Double getMinLandAcres() { return minLandAcres; }
    public void setMinLandAcres(Double minLandAcres) { this.minLandAcres = minLandAcres; }
    public String getLandOwnership() { return landOwnership; }
    public void setLandOwnership(String landOwnership) { this.landOwnership = landOwnership; }
    public String getSocialCategories() { return socialCategories; }
    public void setSocialCategories(String socialCategories) { this.socialCategories = socialCategories; }
    public String getCropCategories() { return cropCategories; }
    public void setCropCategories(String cropCategories) { this.cropCategories = cropCategories; }
    public String getIrrigationTypes() { return irrigationTypes; }
    public void setIrrigationTypes(String irrigationTypes) { this.irrigationTypes = irrigationTypes; }
    public Double getMaxIncome() { return maxIncome; }
    public void setMaxIncome(Double maxIncome) { this.maxIncome = maxIncome; }
    public Boolean getWomenPriority() { return womenPriority; }
    public void setWomenPriority(Boolean womenPriority) { this.womenPriority = womenPriority; }
    public String getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(String requiredDocuments) { this.requiredDocuments = requiredDocuments; }
    public String getApplicationSteps() { return applicationSteps; }
    public void setApplicationSteps(String applicationSteps) { this.applicationSteps = applicationSteps; }
    public String getFullEligibilityText() { return fullEligibilityText; }
    public void setFullEligibilityText(String fullEligibilityText) { this.fullEligibilityText = fullEligibilityText; }
}
