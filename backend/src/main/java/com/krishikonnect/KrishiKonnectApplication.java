package com.krishikonnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"com.agri.market", "com.krishikonnect"})
@AutoConfigurationPackage(basePackages = {"com.agri.market", "com.krishikonnect"})
@EnableScheduling
public class KrishiKonnectApplication {

    public static void main(String[] args) {
        SpringApplication.run(KrishiKonnectApplication.class, args);
    }
}
