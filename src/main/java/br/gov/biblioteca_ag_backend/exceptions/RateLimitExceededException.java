package br.gov.biblioteca_ag_backend.exceptions;

public class RateLimitExceededException extends RuntimeException {

    private final long segundosRestantes;

    public RateLimitExceededException(long segundosRestantes) {
        super("Limite de tentativas excedido. Tente novamente em "
                + segundosRestantes + " segundo(s).");
        this.segundosRestantes = segundosRestantes;
    }

    public long getSegundosRestantes() {
        return segundosRestantes;
    }
}
