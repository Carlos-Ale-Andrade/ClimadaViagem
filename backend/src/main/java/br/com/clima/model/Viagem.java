package br.com.clima.model;

import java.time.LocalDate;

/**
 * Representa uma viagem salva no banco (tabela "viagem").
 * Usamos um "record" do Java: uma classe imutável que já vem com
 * construtor, getters, equals e toString prontos.
 */
public record Viagem(
        Long id,
        String cidade,
        String regiao,
        String pais,
        double latitude,
        double longitude,
        String fusoHorario,
        LocalDate dataChegada,
        int horaChegada,
        int dias,
        String criadoEm) {
}
