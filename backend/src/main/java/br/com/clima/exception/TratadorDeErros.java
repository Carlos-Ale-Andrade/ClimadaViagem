package br.com.clima.exception;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Centraliza o tratamento de erros: qualquer exceção lançada nos controllers
 * vira uma resposta JSON no formato {"erro": "mensagem em português"}.
 * Assim o front-end sempre sabe como ler o erro.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> api(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("erro", e.getMessage()));
    }

    /** Falha nas anotações de validação (@NotBlank, @Min...) do corpo da requisição. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validacao(MethodArgumentNotValidException e) {
        String detalhes = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField())
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest()
                .body(Map.of("erro", "Dados inválidos. Confira os campos: " + detalhes + "."));
    }

    /** Parâmetro obrigatório ausente, tipo errado (ex.: data mal formatada) ou JSON quebrado. */
    @ExceptionHandler({ MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class })
    public ResponseEntity<Map<String, String>> requisicaoRuim(Exception e) {
        return ResponseEntity.badRequest()
                .body(Map.of("erro", "Requisição inválida: confira os parâmetros enviados."));
    }

    /** Qualquer outro erro inesperado: registramos no log e devolvemos mensagem genérica. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> inesperado(Exception e) {
        log.error("Erro inesperado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("erro", "Erro interno. Tente novamente."));
    }
}
