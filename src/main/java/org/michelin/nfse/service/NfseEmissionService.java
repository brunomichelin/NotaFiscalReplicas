package org.michelin.nfse.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.michelin.nfse.exception.NfseIntegrationNotReadyException;
import org.michelin.nfse.exception.SefinRejectionException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.GZIPOutputStream;

@Service
public class NfseEmissionService {

    private final NfseReadinessService readinessService;
    private final DpsXmlService dpsXmlService;
    private final DpsXmlBuilderService dpsXmlBuilderService;
    private final NfseRestClientFactory clientFactory;

    public NfseEmissionService(
            NfseReadinessService readinessService,
            DpsXmlService dpsXmlService,
            DpsXmlBuilderService dpsXmlBuilderService,
            NfseRestClientFactory clientFactory
    ) {
        this.readinessService = readinessService;
        this.dpsXmlService = dpsXmlService;
        this.dpsXmlBuilderService = dpsXmlBuilderService;
        this.clientFactory = clientFactory;
    }

    public EmissionResult emitir(DpsData data) throws Exception {
        var readiness = readinessService.verificar();
        if (!readiness.ready()) {
            throw new NfseIntegrationNotReadyException(readiness.requirements());
        }

        String xmlDps = dpsXmlBuilderService.construir(data);
        String signedXml = dpsXmlService.validateAndSign(xmlDps);
        String compressedXml = gzipBase64(signedXml);
        RestClient restClient = clientFactory.getClient();
        EmissionResponse response = restClient.post()
                .uri("/nfse")
                .body(new EmissionRequest(compressedXml))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, clientResponse) -> {
                    String body = new String(clientResponse.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    throw new SefinRejectionException(clientResponse.getStatusCode().value(), body);
                })
                .body(EmissionResponse.class);

        if (response == null || response.nfseXmlGZipB64() == null || response.nfseXmlGZipB64().isBlank()) {
            throw new IllegalStateException("A Sefin Nacional retornou uma resposta sem o XML da NFS-e.");
        }

        return new EmissionResult(
                response.chaveAcesso(),
                response.idDps(),
                response.dataHoraProcessamento(),
                gunzipBase64(response.nfseXmlGZipB64())
        );
    }

    private String gzipBase64(String value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(value.getBytes(StandardCharsets.UTF_8));
        }
        return Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    private String gunzipBase64(String value) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(value);
        try (var gzip = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(bytes));
             var output = new ByteArrayOutputStream()) {
            gzip.transferTo(output);
            return output.toString(StandardCharsets.UTF_8);
        }
    }

    public record EmissionRequest(@JsonProperty("dpsXmlGZipB64") String dpsXmlGZipB64) {
    }

    public record EmissionResponse(
            Integer tipoAmbiente,
            String versaoAplicativo,
            String dataHoraProcessamento,
            String idDps,
            String chaveAcesso,
            String nfseXmlGZipB64
    ) {
    }

    public record EmissionResult(
            String chaveAcesso,
            String idDps,
            String dataHoraProcessamento,
            String xmlAutorizado
    ) {
    }
}
