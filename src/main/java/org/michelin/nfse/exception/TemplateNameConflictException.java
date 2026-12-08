package org.michelin.nfse.exception;

public class TemplateNameConflictException extends RuntimeException {

    public TemplateNameConflictException(String name) {
        super("Já existe um modelo de DPS com o nome \"" + name + "\".");
    }
}
