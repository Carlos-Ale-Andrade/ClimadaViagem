package br.com.clima.exception;

import org.springframework.http.HttpStatus;

/**
 * Erro "esperado" da nossa API (ex.: dados inválidos, serviço externo fora do ar).
 * Carrega o status HTTP que deve ser devolvido ao front-end.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String mensagem) {
        super(mensagem);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
