package com.krishikonnect.loader;

import com.krishikonnect.entity.CropRequirement;
import com.krishikonnect.repository.CropRequirementRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds sample/demo crop requirement thresholds idempotently across H2, PostgreSQL, and MySQL.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CropRequirementLoader implements CommandLineRunner {

    private final CropRequirementRepository repository;

    @Override
    public void run(String... args) {
        List<CropRequirement> defaults = List.of(
                CropRequirement.builder().cropName("Ragi").minPh(5.0).maxPh(8.0)
                        .nitrogenRequirement(220.0).phosphorusRequirement(20.0).potassiumRequirement(120.0).build(),
                CropRequirement.builder().cropName("Tur Dal").minPh(6.0).maxPh(8.2)
                        .nitrogenRequirement(200.0).phosphorusRequirement(25.0).potassiumRequirement(140.0).build(),
                CropRequirement.builder().cropName("Jowar").minPh(6.0).maxPh(8.5)
                        .nitrogenRequirement(240.0).phosphorusRequirement(22.0).potassiumRequirement(150.0).build(),
                CropRequirement.builder().cropName("Rice").minPh(5.5).maxPh(7.0)
                        .nitrogenRequirement(280.0).phosphorusRequirement(20.0).potassiumRequirement(120.0).build(),
                CropRequirement.builder().cropName("Maize").minPh(5.8).maxPh(7.5)
                        .nitrogenRequirement(300.0).phosphorusRequirement(22.0).potassiumRequirement(140.0).build(),
                CropRequirement.builder().cropName("Cotton").minPh(6.0).maxPh(8.0)
                        .nitrogenRequirement(280.0).phosphorusRequirement(20.0).potassiumRequirement(150.0).build(),
                CropRequirement.builder().cropName("Groundnut").minPh(5.5).maxPh(7.0)
                        .nitrogenRequirement(200.0).phosphorusRequirement(20.0).potassiumRequirement(120.0).build(),
                CropRequirement.builder().cropName("Soybean").minPh(6.0).maxPh(7.0)
                        .nitrogenRequirement(250.0).phosphorusRequirement(25.0).potassiumRequirement(150.0).build(),
                CropRequirement.builder().cropName("Sugarcane").minPh(6.0).maxPh(8.0)
                        .nitrogenRequirement(350.0).phosphorusRequirement(25.0).potassiumRequirement(200.0).build(),
                CropRequirement.builder().cropName("Wheat").minPh(6.0).maxPh(7.5)
                        .nitrogenRequirement(280.0).phosphorusRequirement(20.0).potassiumRequirement(150.0).build()
        );

        int inserted = 0;
        for (CropRequirement req : defaults) {
            if (repository.findByCropNameIgnoreCase(req.getCropName()).isEmpty()) {
                repository.save(req);
                inserted++;
            }
        }
        if (inserted > 0) {
            log.info("Seeded {} demo crop requirements.", inserted);
        }
    }
}
