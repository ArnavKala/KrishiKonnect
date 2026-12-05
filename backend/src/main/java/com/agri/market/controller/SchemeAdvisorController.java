package com.agri.market.controller;

import com.agri.market.dto.FarmerProfileDTO;
import com.agri.market.dto.SchemeMatchDTO;
import com.agri.market.service.SchemeAdvisorService;
import com.agri.market.service.TranslationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/schemes")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://localhost:5174",
        "http://127.0.0.1:5174",
        "http://localhost:5175",
        "http://127.0.0.1:5175"
})
public class SchemeAdvisorController {

    private final SchemeAdvisorService schemeAdvisorService;
    private final TranslationService translationService;

    @Autowired
    public SchemeAdvisorController(SchemeAdvisorService schemeAdvisorService,
                                   TranslationService translationService) {
        this.schemeAdvisorService = schemeAdvisorService;
        this.translationService = translationService;
    }

    @GetMapping
    public ResponseEntity<List<SchemeMatchDTO>> getAllSchemes() {
        return ResponseEntity.ok(schemeAdvisorService.getAllSchemes());
    }

    @PostMapping("/recommend")
    public ResponseEntity<List<SchemeMatchDTO>> recommendSchemes(@RequestBody FarmerProfileDTO profile) {
        return ResponseEntity.ok(schemeAdvisorService.recommendSchemes(profile));
    }

    @PostMapping("/rag")
    @SuppressWarnings("unchecked")
    public ResponseEntity<Map<String, Object>> ragQuery(@RequestBody Map<String, String> payload) {
        String query = payload.getOrDefault("query", "");
        String state = payload.getOrDefault("state", "");
        String language = payload.getOrDefault("language", "en");
        Map<String, Object> result = schemeAdvisorService.answerRagQuery(query, state);

        if (language != null && !"en".equalsIgnoreCase(language)) {
            Object answerObj = result.get("answer");
            if (answerObj instanceof String answerText && !answerText.isBlank()) {
                result.put("answer", translationService.translate(answerText, language));
            }
            Object sourcesObj = result.get("sources");
            if (sourcesObj instanceof List<?> sourcesList) {
                for (Object srcObj : sourcesList) {
                    if (srcObj instanceof Map<?, ?> rawMap) {
                        Map<String, String> srcMap = (Map<String, String>) rawMap;
                        if (srcMap.get("title") != null) {
                            srcMap.put("title", translationService.translate(srcMap.get("title"), language));
                        }
                    }
                }
            }
        }
        return ResponseEntity.ok(result);
    }
}
