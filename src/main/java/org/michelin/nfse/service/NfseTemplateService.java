package org.michelin.nfse.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.michelin.nfse.exception.TemplateNameConflictException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NfseTemplateService {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final DpsLegacyTemplateConverter legacyTemplateConverter;

    public NfseTemplateService(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            DpsLegacyTemplateConverter legacyTemplateConverter
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.legacyTemplateConverter = legacyTemplateConverter;
    }

    public List<NfseTemplate> listar() {
        return jdbcTemplate.query(
                """
                SELECT id, name, dps_data, xml_dps, created_at
                FROM nfse_template
                ORDER BY name
                """,
                (result, rowNumber) -> new NfseTemplate(
                        result.getObject("id", UUID.class),
                        result.getString("name"),
                        deserialize(result.getString("dps_data"), result.getString("xml_dps")),
                        result.getTimestamp("created_at").toInstant()
                )
        );
    }

    public NfseTemplate criar(String name, DpsData data) {
        String normalizedName = name.trim();
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.now();
        try {
            jdbcTemplate.update(
                    "INSERT INTO nfse_template (id, name, xml_dps, dps_data, created_at) VALUES (?, ?, ?, ?, ?)",
                    id,
                    normalizedName,
                    "",
                    serialize(data),
                    Timestamp.from(createdAt)
            );
        } catch (DuplicateKeyException exception) {
            throw new TemplateNameConflictException(normalizedName);
        }
        return new NfseTemplate(id, normalizedName, data, createdAt);
    }

    public boolean excluir(UUID id) {
        return jdbcTemplate.update("DELETE FROM nfse_template WHERE id = ?", id) > 0;
    }

    private String serialize(DpsData data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível serializar os dados do modelo de DPS.", exception);
        }
    }

    private DpsData deserialize(String data, String legacyXml) {
        if (data == null || data.isBlank()) {
            return legacyTemplateConverter.converter(legacyXml);
        }
        try {
            return objectMapper.readValue(data, DpsData.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Não foi possível carregar os dados de um modelo de DPS.", exception);
        }
    }

    public record NfseTemplate(UUID id, String name, DpsData data, Instant createdAt) {
    }
}
