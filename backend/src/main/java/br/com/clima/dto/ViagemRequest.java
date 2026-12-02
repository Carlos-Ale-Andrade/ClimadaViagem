package br.com.clima.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo do POST /api/viagens. As anotações (@NotBlank, @Min...) são verificadas
 * automaticamente pelo Spring antes de o método do controller executar.
 */
public record ViagemRequest(
        @NotBlank @Size(max = 120) String cidade,
        @Size(max = 120) String regiao,
        @Size(max = 120) String pais,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @Size(max = 60) String fusoHorario,
        @NotNull LocalDate dataChegada,
        @NotNull @Min(0) @Max(23) Integer horaChegada,
        @NotNull @Min(1) @Max(30) Integer dias) {
}
