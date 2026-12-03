package br.com.clima.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Resposta completa de GET /api/clima: tudo que a tela de previsão precisa. */
public record ClimaResponse(
        LocalDate chegada,
        int horaChegada,
        HoraClima naChegada,         // clima na hora exata da chegada
        String fonteChegada,         // PREVISAO ou MEDIA_HISTORICA
        List<HoraClima> horas,       // 24 horas do dia da chegada
        Map<LocalDate, List<HoraClima>> horasPorDia,   // 24 horas de CADA dia da estadia (tela de detalhe)
        List<DiaClima> dias,         // um item por dia da estadia
        String aviso,                // texto de alerta (null quando tudo é previsão real)
        List<String> dicas) {        // sugestões do que levar
}
