package org.michelin.nfse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.test.web.servlet.MvcResult;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:nfse-test;DB_CLOSE_DELAY=-1")
class NfseApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void reportsMissingExternalConfigurationWithoutFailingStartup() throws Exception {
        mockMvc.perform(get("/api/v1/nfse/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ready").value(false))
                .andExpect(jsonPath("$.requirements").isArray());
    }

    @Test
    void refusesToEmitUntilCertificateAndSchemaAreConfigured() throws Exception {
        mockMvc.perform(post("/api/v1/nfse/emitir")
                        .contentType("application/json")
                        .content("""
                                {
                                  "serieDps":"1",
                                  "numeroDps":"1",
                                  "cnpjPrestador":"12345678000199",
                                  "documentoTomador":"12345678901",
                                  "nomeTomador":"Cliente",
                                  "codigoMunicipioIbge":"3550308",
                                  "codigoTributacaoNacional":"010101",
                                  "descricaoServico":"Consultoria",
                                  "valorServico":100.00,
                                  "dataCompetencia":"2026-12-02",
                                  "opcaoSimplesNacional":"3",
                                  "regimeApuracaoSimples":"1",
                                  "regimeEspecialTributacao":"0",
                                  "situacaoIssqn":"1",
                                  "retencaoIssqn":"1"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.title").value("Integração não configurada"))
                .andExpect(jsonPath("$.requirements").isArray());
    }

    @Test
    void rejectsInvalidFormFieldsBeforeTryingToEmit() throws Exception {
        mockMvc.perform(post("/api/v1/nfse/emitir")
                        .contentType("application/json")
                        .content("""
                                {"serieDps":"ABC"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Solicitação inválida"))
                .andExpect(jsonPath("$.violations").isArray());
    }

    @Test
    void savesListsAndDeletesReusableDpsTemplates() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/nfse/modelos")
                        .contentType("application/json")
                        .content("""
                                {
                                  "name":"Serviço mensal",
                                  "data":{
                                    "serieDps":"1",
                                    "numeroDps":"1",
                                    "cnpjPrestador":"12345678000199",
                                    "documentoTomador":"12345678901",
                                    "nomeTomador":"Cliente",
                                    "codigoMunicipioIbge":"3550308",
                                    "codigoTributacaoNacional":"010101",
                                    "descricaoServico":"Consultoria",
                                    "valorServico":100.00,
                                    "dataCompetencia":"2026-12-02",
                                    "opcaoSimplesNacional":"3",
                                    "regimeApuracaoSimples":"1",
                                    "regimeEspecialTributacao":"0",
                                    "situacaoIssqn":"1",
                                    "retencaoIssqn":"1"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Serviço mensal"))
                .andExpect(jsonPath("$.data.cnpjPrestador").value("12345678000199"))
                .andReturn();

        UUID id = UUID.fromString(objectMapper.readTree(created.getResponse().getContentAsString())
                .get("id").asText());

        mockMvc.perform(get("/api/v1/nfse/modelos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].name").value("Serviço mensal"))
                .andExpect(jsonPath("$[0].data.numeroDps").value("1"));

        mockMvc.perform(post("/api/v1/nfse/modelos")
                        .contentType("application/json")
                        .content("""
                                {
                                  "name":"Serviço mensal",
                                  "data":{
                                    "serieDps":"1",
                                    "numeroDps":"1",
                                    "cnpjPrestador":"12345678000199",
                                    "documentoTomador":"12345678901",
                                    "nomeTomador":"Cliente",
                                    "codigoMunicipioIbge":"3550308",
                                    "codigoTributacaoNacional":"010101",
                                    "descricaoServico":"Consultoria",
                                    "valorServico":100.00,
                                    "dataCompetencia":"2026-12-02",
                                    "opcaoSimplesNacional":"3",
                                    "regimeApuracaoSimples":"1",
                                    "regimeEspecialTributacao":"0",
                                    "situacaoIssqn":"1",
                                    "retencaoIssqn":"1"
                                  }
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Modelo já cadastrado"));

        mockMvc.perform(delete("/api/v1/nfse/modelos/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/nfse/modelos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(delete("/api/v1/nfse/modelos/{id}", id))
                .andExpect(status().isNotFound());
    }
}
