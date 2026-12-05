package com.agri.market.controller;

import com.agri.market.service.TranslationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/translate")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://localhost:5174",
        "http://127.0.0.1:5174",
        "http://localhost:5175",
        "http://127.0.0.1:5175"
})
public class TranslationController {

    private final TranslationService translationService;

    @Autowired
    public TranslationController(TranslationService translationService) {
        this.translationService = translationService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> translate(@RequestBody Map<String, Object> body) {
        String targetLang = String.valueOf(body.getOrDefault("targetLang", "en"));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("targetLang", targetLang);

        Object textsObj = body.get("texts");
        if (textsObj instanceof List<?> rawList) {
            List<String> inputs = new ArrayList<>(rawList.size());
            for (Object item : rawList) {
                inputs.add(item == null ? "" : String.valueOf(item));
            }
            response.put("translations", translationService.translateBatch(inputs, targetLang));
            return ResponseEntity.ok(response);
        }

        String singleText = body.get("text") == null ? "" : String.valueOf(body.get("text"));
        response.put("translatedText", translationService.translate(singleText, targetLang));
        return ResponseEntity.ok(response);
    }
}
