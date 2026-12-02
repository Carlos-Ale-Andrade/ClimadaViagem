package br.com.clima.dto;

/** Cidade encontrada na busca (geocoding do Open-Meteo). */
public record Cidade(
        String nome,
        String regiao,
        String pais,
        double latitude,
        double longitude,
        String fusoHorario) {
}
