package br.com.clima.util;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;

import br.com.clima.exception.ApiException;

/**
 * Regras de validação do período da viagem, usadas ao consultar o clima
 * e ao salvar uma viagem (para as duas telas seguirem as mesmas regras).
 */
public final class PeriodoViagem {

    public static final int MAX_DIAS_ESTADIA = 30;
    public static final int MAX_DIAS_ANTECEDENCIA = 365;

    private PeriodoViagem() {
    }

    /**
     * @param fuso fuso horário da cidade (ex.: "Europe/Lisbon"); pode ser nulo.
     *             É usado para saber qual é "hoje" no destino.
     */
    public static void validar(LocalDate chegada, int horaChegada, int dias, String fuso) {
        if (horaChegada < 0 || horaChegada > 23) {
            throw erro("A hora de chegada deve estar entre 0 e 23.");
        }
        if (dias < 1 || dias > MAX_DIAS_ESTADIA) {
            throw erro("A estadia deve ter entre 1 e " + MAX_DIAS_ESTADIA + " dias.");
        }
        LocalDate hoje = hojeNoDestino(fuso);
        if (chegada.isBefore(hoje)) {
            throw erro("A data de chegada não pode estar no passado.");
        }
        if (chegada.isAfter(hoje.plusDays(MAX_DIAS_ANTECEDENCIA))) {
            throw erro("A data de chegada deve ser em até 1 ano a partir de hoje.");
        }
    }

    /** Data de hoje no fuso da cidade (ou do servidor, se o fuso não for informado). */
    public static LocalDate hojeNoDestino(String fuso) {
        if (fuso == null || fuso.isBlank()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.now(ZoneId.of(fuso));
        } catch (DateTimeException e) {
            throw erro("Fuso horário inválido: " + fuso);
        }
    }

    private static ApiException erro(String mensagem) {
        return new ApiException(HttpStatus.BAD_REQUEST, mensagem);
    }
}
