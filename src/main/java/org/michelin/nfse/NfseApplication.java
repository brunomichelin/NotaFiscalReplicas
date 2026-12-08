package org.michelin.nfse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NfseApplication {

    public static void main(String[] args) {
        SpringApplication.run(NfseApplication.class, args);
    }
}
