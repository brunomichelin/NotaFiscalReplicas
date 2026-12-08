package org.michelin.nfse.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.michelin.nfse.service.DpsData;
import org.michelin.nfse.service.NfseEmissionService;
import org.michelin.nfse.service.NfseReadinessService;
import org.michelin.nfse.service.NfseTemplateService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/nfse")
public class NfseController {

    private final NfseEmissionService emissionService;
    private final NfseReadinessService readinessService;
    private final NfseTemplateService templateService;

    public NfseController(
            NfseEmissionService emissionService,
            NfseReadinessService readinessService,
            NfseTemplateService templateService
    ) {
        this.emissionService = emissionService;
        this.readinessService = readinessService;
        this.templateService = templateService;
    }

    @GetMapping("/status")
    public NfseReadinessService.Readiness status() {
        return readinessService.verificar();
    }

    @PostMapping("/emitir")
    public ResponseEntity<NfseEmissionService.EmissionResult> emitir(
            @Valid @RequestBody DpsData request
    ) throws Exception {
        return ResponseEntity.ok(emissionService.emitir(request));
    }

    @GetMapping("/modelos")
    public List<NfseTemplateService.NfseTemplate> listarModelos() {
        return templateService.listar();
    }

    @PostMapping("/modelos")
    public ResponseEntity<NfseTemplateService.NfseTemplate> criarModelo(
            @Valid @RequestBody TemplateRequest request
    ) {
        var template = templateService.criar(request.name(), request.data());
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(template.id())
                .toUri();
        return ResponseEntity.created(location).body(template);
    }

    @DeleteMapping("/modelos/{id}")
    public ResponseEntity<Void> excluirModelo(@PathVariable UUID id) {
        if (!templateService.excluir(id)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND, "Modelo de DPS não encontrado.");
        }
        return ResponseEntity.noContent().build();
    }

    public record TemplateRequest(
            @NotBlank(message = "Informe um nome para o modelo.")
            @Size(max = 100, message = "O nome do modelo deve ter no máximo 100 caracteres.")
            String name,
            @NotNull(message = "Informe os dados da DPS.")
            @Valid DpsData data
    ) {
    }
}
