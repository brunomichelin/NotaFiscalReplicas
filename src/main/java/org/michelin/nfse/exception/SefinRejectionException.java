package org.michelin.nfse.exception;

public class SefinRejectionException extends RuntimeException {

    private final int statusCode;
    private final String responseBody;

    public SefinRejectionException(int statusCode, String responseBody) {
        super("A Sefin Nacional rejeitou a solicitação (HTTP " + statusCode + ").");
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
