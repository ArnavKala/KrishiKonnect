package com.krishikonnect.controller;

import com.krishikonnect.dto.ManualSoilRequest;
import com.krishikonnect.dto.SoilAnalysisResponse;
import com.krishikonnect.service.SoilAnalysisService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
        "http://localhost:5173",
        "http://127.0.0.1:5173",
        "http://localhost:5174",
        "http://127.0.0.1:5174",
        "http://localhost:5175",
        "http://127.0.0.1:5175"
})
@RequiredArgsConstructor
public class SoilAnalysisController {

    private final SoilAnalysisService soilAnalysisService;

    @PostMapping(value = "/soil/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SoilAnalysisResponse> analyze(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(soilAnalysisService.analyze(file));
    }

    @PostMapping(value = "/soil/analyze-manual", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SoilAnalysisResponse> analyzeManual(@RequestBody ManualSoilRequest request) {
        return ResponseEntity.ok(soilAnalysisService.analyzeManual(request));
    }

    @GetMapping("/soil/analysis/{id}")
    public ResponseEntity<SoilAnalysisResponse> getAnalysis(@PathVariable Long id) {
        return ResponseEntity.ok(soilAnalysisService.getAnalysis(id));
    }

    @GetMapping("/soil/analyses")
    public ResponseEntity<List<SoilAnalysisResponse>> getRecentAnalyses() {
        return ResponseEntity.ok(soilAnalysisService.getRecentAnalyses());
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "modules", List.of("market-prices", "gov-schemes", "soil-health-analysis", "translation")
        );
    }
}
