package com.agri.market.service;

import com.agri.market.entity.GovScheme;
import com.agri.market.repository.GovSchemeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SchemeAdvisorServiceTest {

    @Mock
    private GovSchemeRepository repository;

    @InjectMocks
    private SchemeAdvisorService service;

    @Test
    @SuppressWarnings("unchecked")
    void answerRagQueryRanksPmKisanFirstForPmKisanPrompt() {
        GovScheme krishiBhagya = new GovScheme();
        krishiBhagya.setSchemeCode("KRISHI-BHAGYA");
        krishiBhagya.setTitle("Krishi Bhagya Yojana (Karnataka Dryland Farm Pond Scheme)");
        krishiBhagya.setLevel("State/UT");
        krishiBhagya.setAllowedStates("Karnataka");
        krishiBhagya.setShortSummary("Farm pond subsidy scheme");
        krishiBhagya.setFullEligibilityText("Dryland farmers in Karnataka are eligible for scheme benefits.");
        krishiBhagya.setRequiredDocuments("Aadhaar,BankPassbook,LandRecord");
        krishiBhagya.setApplicationSteps("1. Register on FRUITS portal.");
        krishiBhagya.setApplyUrl("https://kkisan.karnataka.gov.in/");

        GovScheme pmKisan = new GovScheme();
        pmKisan.setSchemeCode("PM-KISAN");
        pmKisan.setTitle("PM-KISAN (Pradhan Mantri Kisan Samman Nidhi)");
        pmKisan.setLevel("Central");
        pmKisan.setAllowedStates("All");
        pmKisan.setBenefitAmount("₹6,000 / year");
        pmKisan.setShortSummary("Direct income support of ₹6,000/year");
        pmKisan.setFullEligibilityText("All landholding farmer families across India are eligible.");
        pmKisan.setRequiredDocuments("Aadhaar,LandRecord,BankPassbook");
        pmKisan.setApplicationSteps("1. Visit pmkisan.gov.in. 2. Complete e-KYC.");
        pmKisan.setApplyUrl("https://pmkisan.gov.in/");

        when(repository.findAll()).thenReturn(List.of(krishiBhagya, pmKisan));

        Map<String, Object> result = service.answerRagQuery("Tell me about PM-KISAN scheme", "");
        List<Map<String, String>> sources = (List<Map<String, String>>) result.get("sources");

        assertEquals("match", result.get("mode"));
        assertFalse(sources.isEmpty());
        assertEquals("PM-KISAN", sources.get(0).get("schemeCode"));
        assertEquals("Aadhaar, LandRecord, BankPassbook", sources.get(0).get("requiredDocuments"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void answerRagQueryReturnsOverviewForBroadSchemeQuestion() {
        GovScheme pmKisan = new GovScheme();
        pmKisan.setSchemeCode("PM-KISAN");
        pmKisan.setTitle("PM-KISAN (Pradhan Mantri Kisan Samman Nidhi)");
        pmKisan.setBenefitAmount("₹6,000 / year");
        pmKisan.setShortSummary("Direct income support");

        when(repository.findAll()).thenReturn(List.of(pmKisan));

        Map<String, Object> result = service.answerRagQuery("What government schemes are available?", "");
        List<Map<String, String>> sources = (List<Map<String, String>>) result.get("sources");

        assertEquals("overview", result.get("mode"));
        assertEquals(1, sources.size());
        assertEquals("PM-KISAN", sources.get(0).get("schemeCode"));
    }
}
