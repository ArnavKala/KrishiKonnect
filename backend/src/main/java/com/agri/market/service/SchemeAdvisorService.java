package com.agri.market.service;

import com.agri.market.dto.FarmerProfileDTO;
import com.agri.market.dto.SchemeMatchDTO;
import com.agri.market.entity.GovScheme;
import com.agri.market.repository.GovSchemeRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class SchemeAdvisorService {
    private static final Set<String> RAG_STOP_WORDS = Set.of(
            "tell", "about", "what", "which", "who", "whom", "where", "when", "how",
            "does", "did", "are", "was", "were", "the", "for", "with", "and", "or",
            "can", "could", "would", "should", "will", "you", "your", "give", "list",
            "show", "explain", "detail", "details", "info", "information", "please",
            "want", "know", "available", "me", "my", "to", "of", "in", "on", "at",
            "do", "get", "any", "all", "is", "an", "as", "by", "from",
            "government", "govt", "scheme", "schemes", "yojana"
    );
    private static final List<String> FLAGSHIP_CODES = List.of("PM-KISAN", "PMFBY", "KCC");

    private final GovSchemeRepository repository;

    public SchemeAdvisorService(GovSchemeRepository repository) {
        this.repository = repository;
    }

    public List<SchemeMatchDTO> getAllSchemes() {
        List<GovScheme> all = repository.findAll();
        return all.stream().map(scheme -> {
            SchemeMatchDTO dto = baseDto(scheme);
            dto.setMatchStatus("ELIGIBLE");
            dto.setMatchScore(75);
            dto.setQualifyReasons(scheme.getLevel() + " scheme");
            dto.setMissingDocs(Collections.emptyList());
            return dto;
        }).collect(Collectors.toList());
    }

    public List<SchemeMatchDTO> recommendSchemes(FarmerProfileDTO profile) {
        List<GovScheme> all = repository.findAll();
        List<SchemeMatchDTO> matches = new ArrayList<>();
        for (GovScheme scheme : all) {
            matches.add(evaluateScheme(scheme, profile));
        }
        return matches.stream()
                .sorted((a, b) -> Integer.compare(b.getMatchScore(), a.getMatchScore()))
                .collect(Collectors.toList());
    }

    public Map<String, Object> answerRagQuery(String rawQuery, String farmerState) {
        String query = rawQuery == null ? "" : rawQuery.trim();
        String normalizedQuery = query.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
        List<String> allTokens = normalizedQuery.isEmpty()
                ? Collections.emptyList()
                : Arrays.stream(normalizedQuery.split("\\s+"))
                        .filter(tok -> tok.length() >= 2)
                        .distinct()
                        .collect(Collectors.toList());

        List<String> keywords = allTokens.stream()
                .filter(tok -> !RAG_STOP_WORDS.contains(tok))
                .collect(Collectors.toList());

        List<GovScheme> all = repository.findAll();
        Map<String, Object> result = new LinkedHashMap<>();

        // Broad overview queries like "What government schemes are available?"
        if (keywords.isEmpty()) {
            List<GovScheme> featured = pickFlagshipSchemes(all);
            result.put("mode", "overview");
            result.put("answer", formatOverviewAnswer(featured));
            result.put("sources", featured.stream().map(this::toSourceMap).collect(Collectors.toList()));
            return result;
        }

        record ScoredScheme(GovScheme scheme, double score) {}
        List<ScoredScheme> ranked = new ArrayList<>();
        String lowerState = farmerState == null ? "" : farmerState.trim().toLowerCase();

        for (GovScheme s : all) {
            double score = scoreSchemeForRag(s, normalizedQuery, keywords, lowerState);
            if (score > 0) {
                ranked.add(new ScoredScheme(s, score));
            }
        }

        ranked.sort((a, b) -> Double.compare(b.score(), a.score()));
        List<ScoredScheme> top = ranked.stream().limit(3).collect(Collectors.toList());

        if (top.isEmpty()) {
            result.put("mode", "empty");
            result.put("answer", "No exact scheme match was found for your query. Try keywords like PM-KISAN, PMFBY crop insurance, solar pump, drip irrigation, KCC loan, or your state name.");
            result.put("sources", Collections.emptyList());
            return result;
        }

        GovScheme best = top.get(0).scheme();
        result.put("mode", "match");
        result.put("answer", formatMatchAnswer(best));
        result.put("sources", top.stream().map(item -> toSourceMap(item.scheme())).collect(Collectors.toList()));
        return result;
    }

    private List<GovScheme> pickFlagshipSchemes(List<GovScheme> all) {
        List<GovScheme> selected = new ArrayList<>();
        for (String code : FLAGSHIP_CODES) {
            all.stream()
                    .filter(s -> code.equalsIgnoreCase(safe(s.getSchemeCode())))
                    .findFirst()
                    .ifPresent(selected::add);
        }
        for (GovScheme scheme : all) {
            if (selected.size() >= 3) break;
            boolean exists = selected.stream()
                    .anyMatch(s -> safe(s.getSchemeCode()).equalsIgnoreCase(safe(scheme.getSchemeCode())));
            if (!exists) {
                selected.add(scheme);
            }
        }
        return selected;
    }

    private double scoreSchemeForRag(GovScheme s, String normalizedQuery, List<String> keywords, String lowerState) {
        String normCode = normalizeAlphaNum(safe(s.getSchemeCode()));
        String normTitle = normalizeAlphaNum(safe(s.getTitle()));
        String normMeta = normalizeAlphaNum(safe(s.getCategory()) + " " + safe(s.getAllowedStates()) + " " + safe(s.getLevel()));
        String normBody = normalizeAlphaNum(String.join(" ",
                safe(s.getShortSummary()),
                safe(s.getBenefitAmount()),
                safe(s.getRequiredDocuments()),
                safe(s.getApplicationSteps()),
                safe(s.getFullEligibilityText())
        ));

        double score = 0;
        if (!normCode.isEmpty() && containsPhrase(normalizedQuery, normCode)) {
            score += 12.0;
        }
        if (!normTitle.isEmpty() && (containsPhrase(normTitle, normalizedQuery) || containsPhrase(normalizedQuery, normTitle))) {
            score += 8.0;
        }

        for (String tok : keywords) {
            boolean inCodeOrTitle = containsWord(normCode, tok) || containsWord(normTitle, tok);
            if (inCodeOrTitle) {
                score += 4.0;
            } else if (containsWord(normMeta, tok)) {
                score += 2.0;
            } else if (containsWord(normBody, tok) || (tok.length() >= 4 && normBody.contains(tok))) {
                score += 1.0;
            }
        }

        if (score > 0 && !lowerState.isEmpty() && safe(s.getAllowedStates()).toLowerCase().contains(lowerState)) {
            score += 0.5;
        }
        return score;
    }

    private String normalizeAlphaNum(String text) {
        return text.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
    }

    private boolean containsWord(String normalizedText, String token) {
        if (normalizedText.isEmpty() || token.isEmpty()) return false;
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(token) + "(?![a-z0-9])")
                .matcher(normalizedText)
                .find();
    }

    private boolean containsPhrase(String haystack, String needle) {
        if (haystack.isEmpty() || needle.isEmpty()) return false;
        return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(needle) + "(?![a-z0-9])")
                .matcher(haystack)
                .find();
    }

    private String formatCsvList(String raw) {
        if (raw == null || raw.isBlank()) return "";
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.joining(", "));
    }

    private String formatOverviewAnswer(List<GovScheme> featured) {
        if (featured.isEmpty()) {
            return "No schemes are currently available in the database.";
        }
        StringBuilder sb = new StringBuilder("Key Government Schemes for Farmers:\n");
        for (int i = 0; i < featured.size(); i++) {
            GovScheme s = featured.get(i);
            sb.append("\n").append(i + 1).append(". ").append(s.getTitle());
            if (s.getBenefitAmount() != null && !s.getBenefitAmount().isBlank()) {
                sb.append(" — ").append(s.getBenefitAmount());
            }
        }
        return sb.toString().trim();
    }

    private String formatMatchAnswer(GovScheme best) {
        StringBuilder sb = new StringBuilder();
        sb.append(best.getTitle());
        if (best.getBenefitAmount() != null && !best.getBenefitAmount().isBlank()) {
            sb.append("\nBenefit: ").append(best.getBenefitAmount());
        }
        String eligibility = (best.getFullEligibilityText() != null && !best.getFullEligibilityText().isBlank())
                ? best.getFullEligibilityText()
                : safe(best.getShortSummary());
        if (!eligibility.isBlank()) {
            sb.append("\nEligibility: ").append(eligibility);
        }
        String docs = formatCsvList(best.getRequiredDocuments());
        if (!docs.isBlank()) {
            sb.append("\nRequired Documents: ").append(docs);
        }
        if (best.getApplicationSteps() != null && !best.getApplicationSteps().isBlank()) {
            sb.append("\nHow to Apply: ").append(best.getApplicationSteps());
        }
        return sb.toString().trim();
    }

    private Map<String, String> toSourceMap(GovScheme scheme) {
        Map<String, String> src = new LinkedHashMap<>();
        src.put("schemeCode", safe(scheme.getSchemeCode()));
        src.put("title", safe(scheme.getTitle()));
        src.put("level", safe(scheme.getLevel()));
        src.put("benefitAmount", safe(scheme.getBenefitAmount()));
        src.put("shortSummary", safe(scheme.getShortSummary()));
        String eligibility = (scheme.getFullEligibilityText() != null && !scheme.getFullEligibilityText().isBlank())
                ? scheme.getFullEligibilityText()
                : safe(scheme.getShortSummary());
        src.put("eligibility", eligibility);
        src.put("requiredDocuments", formatCsvList(scheme.getRequiredDocuments()));
        src.put("applicationSteps", safe(scheme.getApplicationSteps()));
        src.put("applyUrl", safe(scheme.getApplyUrl()));
        return src;
    }

    private SchemeMatchDTO baseDto(GovScheme scheme) {
        SchemeMatchDTO dto = new SchemeMatchDTO();
        dto.setSchemeCode(scheme.getSchemeCode());
        dto.setTitle(scheme.getTitle());
        dto.setLevel(scheme.getLevel());
        dto.setCategory(scheme.getCategory());
        dto.setShortSummary(scheme.getShortSummary());
        dto.setBenefitAmount(scheme.getBenefitAmount());
        dto.setApplicationSteps(scheme.getApplicationSteps());
        dto.setApplyUrl(scheme.getApplyUrl());
        dto.setDeadlineText(scheme.getDeadlineText());
        return dto;
    }

    private SchemeMatchDTO evaluateScheme(GovScheme scheme, FarmerProfileDTO profile) {
        SchemeMatchDTO dto = baseDto(scheme);
        int score = 40;
        boolean eligible = true;
        List<String> reasons = new ArrayList<>();
        List<String> blockers = new ArrayList<>();
        List<String> missingDocs = new ArrayList<>();

        String farmerState = safe(profile.getState()).trim().toLowerCase();
        Set<String> allowedStates = splitLower(scheme.getAllowedStates());
        if (!allowedStates.isEmpty() && !allowedStates.contains("all") && !allowedStates.contains("nationwide")) {
            if (farmerState.isEmpty() || !allowedStates.contains(farmerState)) {
                eligible = false;
                blockers.add("State restricted to " + scheme.getAllowedStates());
            } else {
                score += 25;
                reasons.add("Available in " + profile.getState());
            }
        } else {
            score += 15;
            reasons.add("Pan-India Central scheme");
        }

        if (scheme.getMinLandAcres() != null && scheme.getMinLandAcres() > 0) {
            double acres = profile.getLandAreaAcres() != null ? profile.getLandAreaAcres() : 0.0;
            if (acres < scheme.getMinLandAcres()) {
                eligible = false;
                blockers.add("Requires at least " + scheme.getMinLandAcres() + " acres");
            } else {
                score += 10;
                reasons.add("Meets landholding criteria");
            }
        }

        String reqOwnership = safe(scheme.getLandOwnership()).trim().toLowerCase();
        String farmerOwnership = safe(profile.getLandOwnership()).trim().toLowerCase();
        if (!reqOwnership.isEmpty() && !reqOwnership.equals("all") && !farmerOwnership.isEmpty() && !reqOwnership.equals(farmerOwnership)) {
            eligible = false;
            blockers.add("Requires " + scheme.getLandOwnership() + " land");
        }

        Set<String> allowedCrops = splitLower(scheme.getCropCategories());
        List<String> farmerCrops = profile.getCropsCultivated() != null ? profile.getCropsCultivated() : Collections.emptyList();
        if (!allowedCrops.isEmpty() && !allowedCrops.contains("all")) {
            boolean anyMatch = farmerCrops.stream()
                    .filter(Objects::nonNull)
                    .map(c -> c.trim().toLowerCase())
                    .anyMatch(allowedCrops::contains);
            if (!anyMatch) {
                eligible = false;
                blockers.add("For " + scheme.getCropCategories() + " growers");
            } else {
                score += 15;
                reasons.add("Matches your crop");
            }
        }

        Set<String> allowedIrr = splitLower(scheme.getIrrigationTypes());
        String farmerIrr = safe(profile.getIrrigationType()).trim().toLowerCase();
        if (!allowedIrr.isEmpty() && !allowedIrr.contains("all") && !farmerIrr.isEmpty() && allowedIrr.contains(farmerIrr)) {
            score += 5;
        }

        if (scheme.getMaxIncome() != null && profile.getAnnualIncome() != null) {
            if (profile.getAnnualIncome() > scheme.getMaxIncome()) {
                eligible = false;
                blockers.add("Income exceeds ₹" + scheme.getMaxIncome().longValue());
            } else {
                score += 5;
            }
        }

        if (Boolean.TRUE.equals(scheme.getWomenPriority())) {
            if (Boolean.TRUE.equals(profile.getIsWomenHeaded())) {
                score += 10;
                reasons.add("Priority for Women farmers/SHG");
            } else {
                eligible = false;
                blockers.add("Women SHG / Women farmer priority scheme");
            }
        }

        Set<String> farmerDocs = profile.getRequiredDocuments() != null
                ? profile.getRequiredDocuments().stream().filter(Objects::nonNull).map(d -> d.trim().toLowerCase()).collect(Collectors.toSet())
                : Collections.emptySet();
        if (scheme.getRequiredDocuments() != null && !scheme.getRequiredDocuments().isBlank()) {
            for (String reqDoc : scheme.getRequiredDocuments().split(",")) {
                String clean = reqDoc.trim();
                if (!clean.isEmpty() && !farmerDocs.contains(clean.toLowerCase())) {
                    missingDocs.add(clean);
                }
            }
        }

        String status;
        if (!eligible) {
            status = "NOT_ELIGIBLE";
            score = Math.min(score, 35);
        } else if (!missingDocs.isEmpty()) {
            status = "PARTIALLY_ELIGIBLE";
            score = Math.max(55, Math.min(90, score - missingDocs.size() * 5));
        } else {
            status = "ELIGIBLE";
            score = Math.min(100, score + 10);
        }

        dto.setMissingDocs(missingDocs);
        dto.setMatchScore(score);
        dto.setMatchStatus(status);
        dto.setQualifyReasons(eligible ? String.join(" • ", reasons) : String.join(" • ", blockers));
        return dto;
    }

    private Set<String> splitLower(String csv) {
        if (csv == null || csv.isBlank()) return Collections.emptySet();
        return Arrays.stream(csv.split(","))
                .map(s -> s.trim().toLowerCase())
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
