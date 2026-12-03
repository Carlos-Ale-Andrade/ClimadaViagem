package br.com.clima.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import br.com.clima.client.OpenMeteoClient;
import br.com.clima.dto.ClimaResponse;
import br.com.clima.dto.DiaClima;
import br.com.clima.dto.HoraClima;
import br.com.clima.util.CodigoTempo;
import br.com.clima.util.PeriodoViagem;

/**
 * Regra de negócio principal do app.
 *
 * Para cada dia da estadia:
 *  - se o dia está dentro da janela de previsão da Open-Meteo (14 dias) -> usa a PREVISÃO REAL;
 *  - se está além disso -> não existe previsão confiável, então calculamos a
 *    MÉDIA HISTÓRICA dos mesmos dias nos últimos 5 anos e deixamos isso bem claro ao usuário.
 */
@Service
public class ClimaService {

    /** Quantos anos do passado entram na média histórica. */
    static final int ANOS_HISTORICO = 5;
    /** Um dia só conta como "dia de chuva" no histórico se choveu pelo menos 1 mm. */
    static final double MM_DIA_CHUVOSO = 1.0;
    /** Uma hora só conta como "hora de chuva" no histórico se choveu pelo menos 0,1 mm. */
    static final double MM_HORA_CHUVOSA = 0.1;

    private final OpenMeteoClient openMeteo;

    public ClimaService(OpenMeteoClient openMeteo) {
        this.openMeteo = openMeteo;
    }

    public ClimaResponse consultar(double lat, double lon, String fuso,
            LocalDate chegada, int horaChegada, int dias) {

        PeriodoViagem.validar(chegada, horaChegada, dias, fuso);

        // 1) Previsão real: devolve ~14 dias a partir de hoje (no fuso do destino)
        JsonNode previsao = openMeteo.buscarPrevisao(lat, lon);
        Map<String, Integer> indiceDiaPrevisao = indexar(previsao.path("daily").path("time"));
        Map<String, Integer> indiceHoraPrevisao = indexar(previsao.path("hourly").path("time"));

        // 2) Separa os dias da estadia entre "tem previsão" e "precisa de histórico"
        List<LocalDate> datas = new ArrayList<>();
        List<LocalDate> semPrevisao = new ArrayList<>();
        for (int i = 0; i < dias; i++) {
            LocalDate d = chegada.plusDays(i);
            datas.add(d);
            if (!indiceDiaPrevisao.containsKey(d.toString())) {
                semPrevisao.add(d);
            }
        }

        // 3) Busca o histórico só se for necessário
        boolean chegadaTemPrevisao = indiceDiaPrevisao.containsKey(chegada.toString());
        Historico historico = null;
        if (!semPrevisao.isEmpty()) {
            historico = new Historico(lat, lon, semPrevisao);
        }

        // 4) Monta a lista de dias
        List<DiaClima> listaDias = new ArrayList<>();
        for (LocalDate d : datas) {
            Integer i = indiceDiaPrevisao.get(d.toString());
            listaDias.add(i != null ? diaDaPrevisao(previsao.path("daily"), d, i) : historico.dia(d));
        }

        // 5) Horas de cada dia da estadia (a tela de detalhe mostra qualquer dia) e do dia da chegada
        Map<LocalDate, List<HoraClima>> horasPorDia = new LinkedHashMap<>();
        for (LocalDate d : datas) {
            horasPorDia.put(d, indiceDiaPrevisao.containsKey(d.toString())
                    ? horasDaPrevisao(previsao.path("hourly"), d, indiceHoraPrevisao)
                    : historico.horas(d));
        }
        List<HoraClima> horas = horasPorDia.get(chegada);
        HoraClima naChegada = horas.stream().filter(h -> h.hora() == horaChegada).findFirst()
                .orElse(horas.isEmpty() ? null : horas.get(0));

        String fonteChegada = chegadaTemPrevisao ? DiaClima.PREVISAO : DiaClima.MEDIA_HISTORICA;
        String aviso = semPrevisao.isEmpty() ? null
                : "A previsão do tempo só é confiável para os próximos " + OpenMeteoClient.DIAS_DE_PREVISAO
                        + " dias. Os dias marcados como \"Média histórica\" mostram o que costuma acontecer"
                        + " nessa época do ano (média dos últimos " + ANOS_HISTORICO + " anos), "
                        + "não uma previsão.";

        return new ClimaResponse(chegada, horaChegada, naChegada, fonteChegada,
                horas, horasPorDia, listaDias, aviso, gerarDicas(listaDias));
    }

    // ------------------------------------------------------------------
    // Previsão real
    // ------------------------------------------------------------------

    private DiaClima diaDaPrevisao(JsonNode daily, LocalDate data, int i) {
        int codigo = inteiro(daily.path("weather_code"), i, 0);
        var desc = CodigoTempo.descrever(codigo);
        return new DiaClima(data,
                numero(daily.path("temperature_2m_max"), i),
                numero(daily.path("temperature_2m_min"), i),
                inteiroOuNulo(daily.path("precipitation_probability_max"), i),
                numero(daily.path("precipitation_sum"), i),
                numero(daily.path("wind_speed_10m_max"), i),
                codigo, desc.texto(), desc.icone(), DiaClima.PREVISAO);
    }

    private List<HoraClima> horasDaPrevisao(JsonNode hourly, LocalDate dia, Map<String, Integer> indice) {
        List<HoraClima> horas = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            Integer i = indice.get(horaTexto(dia, h));
            if (i == null) {
                continue;
            }
            int codigo = inteiro(hourly.path("weather_code"), i, 0);
            var desc = CodigoTempo.descrever(codigo);
            horas.add(new HoraClima(h,
                    numero(hourly.path("temperature_2m"), i),
                    numero(hourly.path("apparent_temperature"), i),
                    inteiroOuNulo(hourly.path("precipitation_probability"), i),
                    numero(hourly.path("precipitation"), i),
                    numero(hourly.path("wind_speed_10m"), i),
                    inteiroOuNulo(hourly.path("relative_humidity_2m"), i),
                    codigo, desc.texto(), desc.icone()));
        }
        return horas;
    }

    // ------------------------------------------------------------------
    // Média histórica
    // ------------------------------------------------------------------

    /**
     * Guarda os dados dos últimos 5 anos para os dias que não têm previsão.
     * Para cada ano, busca o mesmo intervalo de datas (ex.: 10/03 a 15/03 de 2025, 2024...).
     */
    private class Historico {

        /** Uma resposta da API por ano: o JSON e o índice de cada data nele. */
        private record Ano(JsonNode dados, Map<String, Integer> diaria, Map<String, Integer> horaria) {
        }

        private final List<Ano> anos = new ArrayList<>();

        Historico(double lat, double lon, List<LocalDate> datas) {
            LocalDate inicio = datas.get(0);
            LocalDate fim = datas.get(datas.size() - 1);
            for (int a = 1; a <= ANOS_HISTORICO; a++) {
                JsonNode dados = openMeteo.buscarHistorico(lat, lon, inicio.minusYears(a), fim.minusYears(a));
                anos.add(new Ano(dados,
                        indexar(dados.path("daily").path("time")),
                        indexar(dados.path("hourly").path("time"))));
            }
        }

        /** Média dos mesmos dia/mês nos anos anteriores. */
        DiaClima dia(LocalDate data) {
            List<Double> maximas = new ArrayList<>();
            List<Double> minimas = new ArrayList<>();
            List<Double> chuvas = new ArrayList<>();
            List<Double> ventos = new ArrayList<>();
            List<Integer> codigos = new ArrayList<>();

            for (int a = 1; a <= ANOS_HISTORICO; a++) {
                Ano ano = anos.get(a - 1);
                Integer i = ano.diaria().get(data.minusYears(a).toString());
                if (i == null) {
                    continue;
                }
                JsonNode d = ano.dados().path("daily");
                adicionar(maximas, numero(d.path("temperature_2m_max"), i));
                adicionar(minimas, numero(d.path("temperature_2m_min"), i));
                adicionar(chuvas, numero(d.path("precipitation_sum"), i));
                adicionar(ventos, numero(d.path("wind_speed_10m_max"), i));
                Integer codigo = inteiroOuNulo(d.path("weather_code"), i);
                if (codigo != null) {
                    codigos.add(codigo);
                }
            }

            int codigo = maisFrequente(codigos);
            var desc = CodigoTempo.descrever(codigo);
            return new DiaClima(data, media(maximas), media(minimas),
                    percentual(chuvas, MM_DIA_CHUVOSO), media(chuvas), media(ventos),
                    codigo, desc.texto(), desc.icone(), DiaClima.MEDIA_HISTORICA);
        }

        /** Média hora a hora de um dia (24 itens), usando a mesma hora nos anos anteriores. */
        List<HoraClima> horas(LocalDate dia) {
            List<HoraClima> horas = new ArrayList<>();
            for (int h = 0; h < 24; h++) {
                List<Double> temps = new ArrayList<>();
                List<Double> sensacoes = new ArrayList<>();
                List<Double> chuvas = new ArrayList<>();
                List<Double> ventos = new ArrayList<>();
                List<Double> umidades = new ArrayList<>();
                List<Integer> codigos = new ArrayList<>();
                for (int a = 1; a <= ANOS_HISTORICO; a++) {
                    Ano ano = anos.get(a - 1);
                    Integer i = ano.horaria().get(horaTexto(dia.minusYears(a), h));
                    if (i == null) {
                        continue;
                    }
                    JsonNode hr = ano.dados().path("hourly");
                    adicionar(temps, numero(hr.path("temperature_2m"), i));
                    adicionar(sensacoes, numero(hr.path("apparent_temperature"), i));
                    adicionar(chuvas, numero(hr.path("precipitation"), i));
                    adicionar(ventos, numero(hr.path("wind_speed_10m"), i));
                    adicionar(umidades, numero(hr.path("relative_humidity_2m"), i));
                    Integer codigo = inteiroOuNulo(hr.path("weather_code"), i);
                    if (codigo != null) {
                        codigos.add(codigo);
                    }
                }
                if (temps.isEmpty()) {
                    continue;
                }
                int codigo = maisFrequente(codigos);
                var desc = CodigoTempo.descrever(codigo);
                Double umidade = media(umidades);
                horas.add(new HoraClima(h, media(temps), media(sensacoes),
                        percentual(chuvas, MM_HORA_CHUVOSA), media(chuvas), media(ventos),
                        umidade == null ? null : (int) Math.round(umidade),
                        codigo, desc.texto(), desc.icone()));
            }
            return horas;
        }
    }

    // ------------------------------------------------------------------
    // Dicas do que levar
    // ------------------------------------------------------------------

    private List<String> gerarDicas(List<DiaClima> dias) {
        double max = dias.stream().map(DiaClima::tempMax).filter(v -> v != null)
                .mapToDouble(Double::doubleValue).max().orElse(Double.NaN);
        double min = dias.stream().map(DiaClima::tempMin).filter(v -> v != null)
                .mapToDouble(Double::doubleValue).min().orElse(Double.NaN);
        boolean chuva = dias.stream().anyMatch(d -> d.chanceChuva() != null && d.chanceChuva() >= 40);

        List<String> dicas = new ArrayList<>();
        if (chuva) {
            dicas.add("☂️ Leve guarda-chuva ou capa de chuva: há boa chance de chuva em algum dia.");
        }
        if (!Double.isNaN(max) && max >= 28) {
            dicas.add("🕶️ Faz calor: leve roupas leves, protetor solar e garrafa de água.");
        }
        if (!Double.isNaN(min) && min <= 15) {
            dicas.add("🧥 Pode fazer frio: leve um casaco, principalmente para a manhã e a noite.");
        }
        if (dicas.isEmpty()) {
            dicas.add("👕 Clima ameno: roupas confortáveis e um agasalho leve já resolvem.");
        }
        return dicas;
    }

    // ------------------------------------------------------------------
    // Funções auxiliares para ler JSON e fazer contas
    // ------------------------------------------------------------------

    /** Cria um mapa "texto da data/hora" -> posição na lista, para achar valores rapidamente. */
    private static Map<String, Integer> indexar(JsonNode listaDeTempos) {
        Map<String, Integer> mapa = new HashMap<>();
        for (int i = 0; i < listaDeTempos.size(); i++) {
            mapa.put(listaDeTempos.get(i).asText(), i);
        }
        return mapa;
    }

    /** Formato usado pela API nas horas: 2026-12-03T14:00 */
    private static String horaTexto(LocalDate dia, int hora) {
        return String.format("%sT%02d:00", dia, hora);
    }

    /** Lê o número na posição i, ou null se não existir (a API manda null quando não tem o dado). */
    private static Double numero(JsonNode lista, int i) {
        JsonNode v = lista.get(i);
        return (v == null || v.isNull()) ? null : arredondar(v.asDouble());
    }

    private static Integer inteiroOuNulo(JsonNode lista, int i) {
        JsonNode v = lista.get(i);
        return (v == null || v.isNull()) ? null : (int) Math.round(v.asDouble());
    }

    private static int inteiro(JsonNode lista, int i, int padrao) {
        Integer v = inteiroOuNulo(lista, i);
        return v == null ? padrao : v;
    }

    private static void adicionar(List<Double> lista, Double valor) {
        if (valor != null) {
            lista.add(valor);
        }
    }

    private static Double media(List<Double> valores) {
        if (valores.isEmpty()) {
            return null;
        }
        return arredondar(valores.stream().mapToDouble(Double::doubleValue).average().orElse(0));
    }

    /** Porcentagem (0-100) de valores que chegam ao limite informado. Ex.: % de anos com chuva. */
    private static Integer percentual(List<Double> valores, double limite) {
        if (valores.isEmpty()) {
            return null;
        }
        long quantos = valores.stream().filter(v -> v >= limite).count();
        return (int) Math.round(100.0 * quantos / valores.size());
    }

    /** Código de tempo que mais se repetiu (a "moda"). Sem dados, devolve 0. */
    private static int maisFrequente(List<Integer> codigos) {
        Map<Integer, Integer> contagem = new HashMap<>();
        int melhor = 0;
        int maior = 0;
        for (int c : codigos) {
            int total = contagem.merge(c, 1, Integer::sum);
            if (total > maior) {
                maior = total;
                melhor = c;
            }
        }
        return melhor;
    }

    private static double arredondar(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
