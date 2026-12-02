package br.com.clima.dto;

/** Clima de uma hora do dia (previsão real ou média histórica daquela hora). */
public record HoraClima(
        int hora,
        Double temperatura,      // °C
        Integer chanceChuva,     // 0 a 100 (%)
        Double precipitacao,     // mm
        int codigo,              // código WMO do tempo (0 = céu limpo, 61 = chuva...)
        String condicao,         // texto em português
        String icone) {          // emoji
}
