package com.agri.market.dto;

import java.util.List;

public class SchemeMatchDTO {
    private String schemeCode;
    private String title;
    private String level;
    private String category;
    private String shortSummary;
    private String benefitAmount;
    private String applicationSteps;
    private String matchStatus; // ELIGIBLE, PARTIALLY_ELIGIBLE, NOT_ELIGIBLE
    private int matchScore; // 0-100
    private String qualifyReasons; // human-readable reasons
    private List<String> missingDocs;
    private String applyUrl;
    private String deadlineText;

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

    public String getApplicationSteps() { return applicationSteps; }
    public void setApplicationSteps(String applicationSteps) { this.applicationSteps = applicationSteps; }

    public String getMatchStatus() { return matchStatus; }
    public void setMatchStatus(String matchStatus) { this.matchStatus = matchStatus; }

    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }

    public String getQualifyReasons() { return qualifyReasons; }
    public void setQualifyReasons(String qualifyReasons) { this.qualifyReasons = qualifyReasons; }

    public List<String> getMissingDocs() { return missingDocs; }
    public void setMissingDocs(List<String> missingDocs) { this.missingDocs = missingDocs; }

    public String getApplyUrl() { return applyUrl; }
    public void setApplyUrl(String applyUrl) { this.applyUrl = applyUrl; }

    public String getDeadlineText() { return deadlineText; }
    public void setDeadlineText(String deadlineText) { this.deadlineText = deadlineText; }
}
