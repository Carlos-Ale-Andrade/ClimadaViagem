package br.com.clima.dto;

/** Clima de uma hora do dia (previsão real ou média histórica daquela hora). */
public record HoraClima(
        int hora,
        Double temperatura,      // °C
        Double sensacao,         // sensação térmica, °C
        Integer chanceChuva,     // 0 a 100 (%)
        Double precipitacao,     // mm
        Double vento,            // km/h
        Integer umidade,         // 0 a 100 (%)
        int codigo,              // código WMO do tempo (0 = céu limpo, 61 = chuva...)
        String condicao,         // texto em português
        String icone) {          // emoji
}
