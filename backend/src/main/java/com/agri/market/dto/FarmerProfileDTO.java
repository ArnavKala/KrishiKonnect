package com.agri.market.dto;

import java.util.List;

public class FarmerProfileDTO {
    private String fullName;
    private String state;
    private String district;
    private String pincode;
    private Double landAreaAcres;
    private String landOwnership;
    private List<String> cropsCultivated;
    private String irrigationType;
    private Double annualIncome;
    private String socialCategory; // General, SC, ST, OBC, Minority, Women, SeniorCitizen
    private Boolean isWomenHeaded;
    private Boolean isFirstTimeFarmer;
    private Boolean hasBankAccount;
    private Boolean hasAadhar;
    private List<String> requiredDocuments;
    private String preferredLanguage;

    // Getters and Setters
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getPincode() { return pincode; }
    public void setPincode(String pincode) { this.pincode = pincode; }

    public Double getLandAreaAcres() { return landAreaAcres; }
    public void setLandAreaAcres(Double landAreaAcres) { this.landAreaAcres = landAreaAcres; }

    public String getLandOwnership() { return landOwnership; }
    public void setLandOwnership(String landOwnership) { this.landOwnership = landOwnership; }

    public List<String> getCropsCultivated() { return cropsCultivated; }
    public void setCropsCultivated(List<String> cropsCultivated) { this.cropsCultivated = cropsCultivated; }

    public String getIrrigationType() { return irrigationType; }
    public void setIrrigationType(String irrigationType) { this.irrigationType = irrigationType; }

    public Double getAnnualIncome() { return annualIncome; }
    public void setAnnualIncome(Double annualIncome) { this.annualIncome = annualIncome; }

    public String getSocialCategory() { return socialCategory; }
    public void setSocialCategory(String socialCategory) { this.socialCategory = socialCategory; }

    public Boolean getIsWomenHeaded() { return isWomenHeaded; }
    public void setIsWomenHeaded(Boolean isWomenHeaded) { this.isWomenHeaded = isWomenHeaded; }

    public Boolean getIsFirstTimeFarmer() { return isFirstTimeFarmer; }
    public void setIsFirstTimeFarmer(Boolean isFirstTimeFarmer) { this.isFirstTimeFarmer = isFirstTimeFarmer; }

    public Boolean getHasBankAccount() { return hasBankAccount; }
    public void setHasBankAccount(Boolean hasBankAccount) { this.hasBankAccount = hasBankAccount; }

    public Boolean getHasAadhar() { return hasAadhar; }
    public void setHasAadhar(Boolean hasAadhar) { this.hasAadhar = hasAadhar; }

    public List<String> getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(List<String> requiredDocuments) { this.requiredDocuments = requiredDocuments; }

    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
}
