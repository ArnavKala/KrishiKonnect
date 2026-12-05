package com.agri.market.loader;

import com.agri.market.entity.GovScheme;
import com.agri.market.repository.GovSchemeRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;

@Component
public class SchemeDataLoader implements CommandLineRunner {
    private final GovSchemeRepository repository;
    private final ObjectMapper mapper = new ObjectMapper();

    public SchemeDataLoader(GovSchemeRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) throws Exception {
        // Load JSON from classpath (src/main/resources/data/schemes.json)
        ClassPathResource resource = new ClassPathResource("data/schemes.json");
        if (!resource.exists()) {
            System.out.println("[SchemeDataLoader] No schemes.json found in resources/data – skipping load.");
            return;
        }
        try (InputStream is = resource.getInputStream()) {
            List<GovScheme> schemes = mapper.readValue(is, new TypeReference<List<GovScheme>>() {});
            repository.saveAll(schemes);
            System.out.println("[SchemeDataLoader] Loaded " + schemes.size() + " schemes into DB.");
        } catch (Exception e) {
            System.err.println("[SchemeDataLoader] Failed to load schemes: " + e.getMessage());
        }
    }
}
