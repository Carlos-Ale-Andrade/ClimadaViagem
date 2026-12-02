package br.com.clima.dto;

import java.time.LocalDate;

/** Clima de um dia da estadia. O campo "fonte" diz se é previsão real ou média histórica. */
public record DiaClima(
        LocalDate data,
        Double tempMax,
        Double tempMin,
        Integer chanceChuva,     // 0 a 100 (%)
        Double precipitacao,     // mm no dia
        Double ventoMax,         // km/h
        int codigo,
        String condicao,
        String icone,
        String fonte) {          // "PREVISAO" ou "MEDIA_HISTORICA"

    public static final String PREVISAO = "PREVISAO";
    public static final String MEDIA_HISTORICA = "MEDIA_HISTORICA";
}
