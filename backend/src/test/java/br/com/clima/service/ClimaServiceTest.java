package br.com.clima.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.clima.client.OpenMeteoClient;
import br.com.clima.dto.ClimaResponse;
import br.com.clima.dto.DiaClima;

/**
 * Testa a regra de negócio do clima. O OpenMeteoClient é "simulado" (Mockito) só
 * dentro do teste, devolvendo JSONs no mesmo formato da API real; o app em si não usa dados falsos.
 */
class ClimaServiceTest {

    private final ObjectMapper json = new ObjectMapper();
    private final LocalDate hoje = LocalDate.now();
    private OpenMeteoClient client;
    private ClimaService service;

    @BeforeEach
    void preparar() throws Exception {
        client = mock(OpenMeteoClient.class);
        service = new ClimaService(client);
        when(client.buscarPrevisao(anyDouble(), anyDouble())).thenReturn(previsao14Dias());
        when(client.buscarHistorico(anyDouble(), anyDouble(), any(), any())).thenAnswer(inv ->
                historico(inv.getArgument(2), inv.getArgument(3)));
    }

    @Test
    void diasDentroDaJanelaUsamPrevisaoReal() {
        ClimaResponse r = service.consultar(1, 1, "UTC", hoje.plusDays(2), 15, 3);

        assertEquals(3, r.dias().size());
        assertTrue(r.dias().stream().allMatch(d -> DiaClima.PREVISAO.equals(d.fonte())));
        assertNull(r.aviso());
        assertEquals(DiaClima.PREVISAO, r.fonteChegada());
        assertEquals(24, r.horas().size());
        assertEquals(15, r.naChegada().hora());
        assertEquals(22.0, r.dias().get(0).tempMax());          // valor veio do JSON da previsão
        assertEquals(3, r.horasPorDia().size());                // 24 horas de cada dia da estadia
        assertTrue(r.horasPorDia().values().stream().allMatch(h -> h.size() == 24));
        assertEquals(17.5, r.horasPorDia().get(hoje.plusDays(3)).get(10).temperatura());
        assertEquals(12.0, r.horasPorDia().get(hoje.plusDays(3)).get(10).vento());
        assertEquals(60, r.horasPorDia().get(hoje.plusDays(3)).get(10).umidade());
        verify(client, never()).buscarHistorico(anyDouble(), anyDouble(), any(), any());
    }

    @Test
    void diasForaDaJanelaUsamMediaHistoricaComAviso() {
        ClimaResponse r = service.consultar(1, 1, "UTC", hoje.plusDays(60), 9, 2);

        assertTrue(r.dias().stream().allMatch(d -> DiaClima.MEDIA_HISTORICA.equals(d.fonte())));
        assertNotNull(r.aviso());
        assertEquals(DiaClima.MEDIA_HISTORICA, r.fonteChegada());
        assertEquals(30.0, r.dias().get(0).tempMax());          // média dos 5 anos (todos 30)
        assertEquals(40, r.dias().get(0).chanceChuva());        // choveu em 2 dos 5 anos
        assertEquals(24, r.horas().size());
        assertEquals(9, r.naChegada().hora());
        assertEquals(2, r.horasPorDia().size());                // também há horas do 2º dia (média histórica)
        assertEquals(24, r.horasPorDia().get(hoje.plusDays(61)).size());
        assertEquals(25.0, r.horasPorDia().get(hoje.plusDays(61)).get(5).temperatura());
    }

    @Test
    void estadiaPodeMisturarPrevisaoEHistorico() {
        // chega no dia 12 (ainda tem previsão) e fica 5 dias: dias 12 e 13 previsão; 14, 15 e 16 histórico
        ClimaResponse r = service.consultar(1, 1, "UTC", hoje.plusDays(12), 12, 5);

        assertEquals(DiaClima.PREVISAO, r.dias().get(0).fonte());
        assertEquals(DiaClima.PREVISAO, r.dias().get(1).fonte());
        assertEquals(DiaClima.MEDIA_HISTORICA, r.dias().get(2).fonte());
        assertEquals(DiaClima.MEDIA_HISTORICA, r.dias().get(4).fonte());
        assertNotNull(r.aviso());
        assertEquals(DiaClima.PREVISAO, r.fonteChegada());
    }

    @Test
    void geraDicaDeGuardaChuvaQuandoHaChanceAlta() {
        ClimaResponse r = service.consultar(1, 1, "UTC", hoje.plusDays(60), 12, 2);
        assertTrue(r.dicas().stream().anyMatch(d -> d.contains("guarda-chuva")));
    }

    // ---------- JSONs no formato da API Open-Meteo ----------

    /** Previsão de 14 dias: máx. 22 °C, 70 % de chuva no dia 0, sem chuva nos demais. */
    private JsonNode previsao14Dias() throws Exception {
        StringBuilder dias = new StringBuilder();
        StringBuilder horas = new StringBuilder();
        for (int i = 0; i < 14; i++) {
            dias.append(i > 0 ? "," : "").append('"').append(hoje.plusDays(i)).append('"');
            for (int h = 0; h < 24; h++) {
                horas.append(horas.length() > 0 ? "," : "")
                        .append(String.format("\"%sT%02d:00\"", hoje.plusDays(i), h));
            }
        }
        String n = "14";
        return json.readTree("""
                {"daily":{"time":[%s],
                  "weather_code":%s,"temperature_2m_max":%s,"temperature_2m_min":%s,
                  "precipitation_sum":%s,"precipitation_probability_max":%s,"wind_speed_10m_max":%s},
                 "hourly":{"time":[%s],
                  "temperature_2m":%s,"apparent_temperature":%s,"precipitation_probability":%s,
                  "precipitation":%s,"weather_code":%s,"wind_speed_10m":%s,"relative_humidity_2m":%s}}
                """.formatted(dias,
                repetir(14, "0"), repetir(14, "22.0"), repetir(14, "12.0"),
                repetir(14, "0.0"), repetir(14, "10"), repetir(14, "18.0"),
                horas,
                repetir(14 * 24, "17.5"), repetir(14 * 24, "16.0"), repetir(14 * 24, "5"),
                repetir(14 * 24, "0.0"), repetir(14 * 24, "1"), repetir(14 * 24, "12.0"), repetir(14 * 24, "60")));
    }

    /**
     * Histórico de um ano: todos os dias com máx. 30 °C, e chuva (5 mm) só nos anos
     * de 2 em 5 (usamos o ano da data para decidir), resultando em 40 % de chance nos testes.
     */
    private JsonNode historico(LocalDate inicio, LocalDate fim) throws Exception {
        boolean choveu = (inicio.getYear() % 5) < 2;   // 2 de cada 5 anos consecutivos
        StringBuilder dias = new StringBuilder();
        StringBuilder horas = new StringBuilder();
        int total = 0;
        for (LocalDate d = inicio; !d.isAfter(fim); d = d.plusDays(1)) {
            dias.append(total > 0 ? "," : "").append('"').append(d).append('"');
            for (int h = 0; h < 24; h++) {
                horas.append(horas.length() > 0 ? "," : "").append(String.format("\"%sT%02d:00\"", d, h));
            }
            total++;
        }
        String chuvaDia = choveu ? "5.0" : "0.0";
        String chuvaHora = choveu ? "0.5" : "0.0";
        return json.readTree("""
                {"daily":{"time":[%s],"weather_code":%s,"temperature_2m_max":%s,
                  "temperature_2m_min":%s,"precipitation_sum":%s,"wind_speed_10m_max":%s},
                 "hourly":{"time":[%s],"temperature_2m":%s,"apparent_temperature":%s,"precipitation":%s,
                  "weather_code":%s,"wind_speed_10m":%s,"relative_humidity_2m":%s}}
                """.formatted(dias,
                repetir(total, choveu ? "61" : "0"), repetir(total, "30.0"), repetir(total, "20.0"),
                repetir(total, chuvaDia), repetir(total, "12.0"),
                horas,
                repetir(total * 24, "25.0"), repetir(total * 24, "26.0"), repetir(total * 24, chuvaHora),
                repetir(total * 24, choveu ? "61" : "0"), repetir(total * 24, "10.0"), repetir(total * 24, "70")));
    }

    private static String repetir(int vezes, String valor) {
        return "[" + String.join(",", java.util.Collections.nCopies(vezes, valor)) + "]";
    }
}
