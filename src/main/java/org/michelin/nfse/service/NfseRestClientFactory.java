package org.michelin.nfse.service;

import jakarta.annotation.PreDestroy;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.michelin.nfse.config.NfseProperties;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;

@Component
public class NfseRestClientFactory {

    private final NfseProperties properties;
    private CloseableHttpClient httpClient;
    private RestClient restClient;

    public NfseRestClientFactory(NfseProperties properties) {
        this.properties = properties;
    }

    public synchronized RestClient getClient() throws Exception {
        if (restClient == null) {
            char[] password = properties.certificatePassword().toCharArray();
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            try (InputStream input = Files.newInputStream(Path.of(properties.certificatePath()))) {
                keyStore.load(input, password);
            }

            var sslContext = SSLContextBuilder.create()
                    .loadKeyMaterial(keyStore, password)
                    .build();
            var sslSocketFactory = SSLConnectionSocketFactoryBuilder.create()
                    .setSslContext(sslContext)
                    .build();
            var connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
                    .setSSLSocketFactory(sslSocketFactory)
                    .build();
            httpClient = HttpClients.custom()
                    .setConnectionManager(connectionManager)
                    .build();
            restClient = RestClient.builder()
                    .baseUrl(properties.apiUrl())
                    .requestFactory(new HttpComponentsClientHttpRequestFactory(httpClient))
                    .defaultHeader("Content-Type", "application/json")
                    .defaultHeader("Accept", "application/json")
                    .build();
        }
        return restClient;
    }

    @PreDestroy
    public void close() throws Exception {
        if (httpClient != null) {
            httpClient.close();
        }
    }
}
