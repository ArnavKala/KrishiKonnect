package com.agri.market.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TranslationService {

    private static final Set<String> SUPPORTED_LANGS = Set.of("en", "hi", "kn", "mr");
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public String translate(String text, String targetLang) {
        if (text == null || text.isBlank() || targetLang == null) {
            return text;
        }
        String lang = targetLang.trim().toLowerCase();
        if ("en".equals(lang) || !SUPPORTED_LANGS.contains(lang)) {
            return text;
        }

        String cacheKey = lang + "::" + text;
        String cached = cache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        try {
            String encoded = URLEncoder.encode(text, StandardCharsets.UTF_8);
            URI uri = URI.create("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl="
                    + lang + "&dt=t&q=" + encoded);

            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(4))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && response.body() != null) {
                JsonNode root = mapper.readTree(response.body());
                JsonNode segments = root.get(0);
                if (segments != null && segments.isArray()) {
                    StringBuilder sb = new StringBuilder();
                    for (JsonNode seg : segments) {
                        if (seg.isArray() && seg.size() > 0 && !seg.get(0).isNull()) {
                            sb.append(seg.get(0).asText());
                        }
                    }
                    String translated = sb.toString().trim();
                    if (!translated.isEmpty()) {
                        cache.put(cacheKey, translated);
                        return translated;
                    }
                }
            }
        } catch (Exception ignored) {
            // Fallback gracefully to original English text if offline or blocked
        }
        return text;
    }

    public List<String> translateBatch(List<String> texts, String targetLang) {
        if (texts == null || texts.isEmpty()) {
            return Collections.emptyList();
        }
        String lang = targetLang == null ? "en" : targetLang.trim().toLowerCase();
        if ("en".equals(lang) || !SUPPORTED_LANGS.contains(lang)) {
            return texts;
        }

        // Deduplicate while translating in order
        Map<String, String> localResolved = new HashMap<>();
        List<String> result = new ArrayList<>(texts.size());
        for (String item : texts) {
            if (item == null || item.isBlank()) {
                result.add(item);
                continue;
            }
            String translated = localResolved.computeIfAbsent(item, k -> translate(k, lang));
            result.add(translated);
        }
        return result;
    }
}
