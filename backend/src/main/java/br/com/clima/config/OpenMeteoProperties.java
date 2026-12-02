package br.com.clima.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Endereços da API Open-Meteo, lidos do application.properties (prefixo clima.openmeteo).
 * Ficam em configuração (e não "fixos" no código) para facilitar testes e trocas.
 */
@ConfigurationProperties(prefix = "clima.openmeteo")
public record OpenMeteoProperties(String geocodingUrl, String forecastUrl, String archiveUrl) {
}
