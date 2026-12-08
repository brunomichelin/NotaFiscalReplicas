package org.michelin.nfse.service;

import org.michelin.nfse.config.NfseProperties;
import org.springframework.stereotype.Service;

import javax.xml.XMLConstants;
import javax.xml.validation.SchemaFactory;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

@Service
public class NfseReadinessService {

    private final NfseProperties properties;

    public NfseReadinessService(NfseProperties properties) {
        this.properties = properties;
    }

    public Readiness verificar() {
        List<String> requirements = new ArrayList<>();
        if (!isValidApiUrl(properties.apiUrl())) {
            requirements.add("URL da API da Sefin Nacional");
        }
        if (isBlank(properties.certificatePassword())) {
            requirements.add("Senha do certificado A1");
        }
        if (!hasUsableCertificate()) {
            requirements.add("Arquivo do certificado A1 (.pfx/.p12)");
        }
        if (!hasUsableSchema()) {
            requirements.add("Schema XSD oficial da DPS");
        }
        return new Readiness(requirements.isEmpty(), List.copyOf(requirements));
    }

    private boolean hasUsableCertificate() {
        if (isBlank(properties.certificatePath()) || isBlank(properties.certificatePassword())) {
            return false;
        }
        try (InputStream input = Files.newInputStream(Path.of(properties.certificatePath()))) {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            char[] password = properties.certificatePassword().toCharArray();
            keyStore.load(input, password);
            var aliases = keyStore.aliases();
            while (aliases.hasMoreElements()) {
                String alias = aliases.nextElement();
                if (keyStore.isKeyEntry(alias) && keyStore.getKey(alias, password) != null) {
                    var certificate = keyStore.getCertificate(alias);
                    if (certificate instanceof X509Certificate x509Certificate) {
                        x509Certificate.checkValidity();
                        return true;
                    }
                }
            }
            return false;
        } catch (RuntimeException exception) {
            return false;
        } catch (Exception exception) {
            return false;
        }
    }

    private boolean hasUsableSchema() {
        try {
            if (isBlank(properties.dpsSchemaPath())
                    || !Files.isRegularFile(Path.of(properties.dpsSchemaPath()))) {
                return false;
            }
            var schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            schemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "file");
            schemaFactory.newSchema(Path.of(properties.dpsSchemaPath()).toFile());
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private boolean isValidApiUrl(String value) {
        if (isBlank(value)) {
            return false;
        }
        try {
            var uri = java.net.URI.create(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record Readiness(boolean ready, List<String> requirements) {
    }
}
