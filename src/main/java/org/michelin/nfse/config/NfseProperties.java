package org.michelin.nfse.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nfse")
public record NfseProperties(
        String apiUrl,
        String certificatePath,
        String certificatePassword,
        String dpsSchemaPath
) {
}
