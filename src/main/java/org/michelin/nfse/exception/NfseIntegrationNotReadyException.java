package org.michelin.nfse.exception;

import java.util.List;

public class NfseIntegrationNotReadyException extends RuntimeException {

    private final List<String> requirements;

    public NfseIntegrationNotReadyException(List<String> requirements) {
        super("A integração com a NFS-e Nacional ainda não está configurada.");
        this.requirements = List.copyOf(requirements);
    }

    public List<String> getRequirements() {
        return requirements;
    }
}
