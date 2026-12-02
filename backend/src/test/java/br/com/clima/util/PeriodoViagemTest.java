package br.com.clima.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import br.com.clima.exception.ApiException;

/** Testa as regras de validação do período da viagem. */
class PeriodoViagemTest {

    private final LocalDate hoje = LocalDate.now();

    @Test
    void aceitaPeriodoValido() {
        assertDoesNotThrow(() -> PeriodoViagem.validar(hoje.plusDays(10), 12, 5, null));
    }

    @Test
    void aceitaChegadaHoje() {
        assertDoesNotThrow(() -> PeriodoViagem.validar(hoje, 0, 1, "UTC"));
    }

    @Test
    void recusaDataNoPassado() {
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.minusDays(3), 12, 5, "UTC"));
    }

    @Test
    void recusaDataMuitoDistante() {
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.plusDays(400), 12, 5, "UTC"));
    }

    @Test
    void recusaEstadiaForaDoLimite() {
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.plusDays(2), 12, 0, null));
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.plusDays(2), 12, 31, null));
    }

    @Test
    void recusaHoraInvalida() {
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.plusDays(2), 24, 3, null));
    }

    @Test
    void recusaFusoInvalido() {
        assertThrows(ApiException.class, () -> PeriodoViagem.validar(hoje.plusDays(2), 12, 3, "Marte/Olympus"));
    }
}
