package br.com.clima.client;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.clima.config.OpenMeteoProperties;
import br.com.clima.dto.Cidade;
import br.com.clima.exception.ApiException;
import br.com.clima.repository.CacheRepository;

/**
 * Único lugar do sistema que conversa com a API Open-Meteo (gratuita e sem chave).
 * São três serviços:
 *  - geocoding: transforma o nome da cidade em latitude/longitude;
 *  - forecast:  previsão do tempo real (até ~14 dias à frente);
 *  - archive:   dados históricos (usados para estimar datas mais distantes).
 * Toda resposta passa pelo cache em SQLite antes de ir para a internet.
 */
@Component
public class OpenMeteoClient {

    // Tempo de validade de cada tipo de dado no cache
    private static final Duration VALIDADE_CIDADES = Duration.ofDays(7);
    private static final Duration VALIDADE_PREVISAO = Duration.ofHours(1);
    private static final Duration VALIDADE_HISTORICO = Duration.ofDays(30);

    /** Quantidade de dias de previsão pedida à API. */
    public static final int DIAS_DE_PREVISAO = 14;

    private final RestClient http;
    private final OpenMeteoProperties props;
    private final CacheRepository cache;
    private final ObjectMapper json;

    public OpenMeteoClient(OpenMeteoProperties props, CacheRepository cache, ObjectMapper json) {
        // Timeouts para o app não ficar travado se a internet estiver ruim
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(5_000);
        fabrica.setReadTimeout(15_000);
        this.http = RestClient.builder().requestFactory(fabrica).build();
        this.props = props;
        this.cache = cache;
        this.json = json;
    }

    /** Procura cidades pelo nome (até 6 resultados, nomes em português). */
    public List<Cidade> buscarCidades(String nome) {
        String url = UriComponentsBuilder.fromUriString(props.geocodingUrl())
                .queryParam("name", nome)
                .queryParam("count", 6)
                .queryParam("language", "pt")
                .queryParam("format", "json")
                .build().encode().toUriString();

        JsonNode resposta = buscarJson(url, VALIDADE_CIDADES);
        List<Cidade> cidades = new ArrayList<>();
        for (JsonNode r : resposta.path("results")) {   // "results" não existe quando nada é encontrado
            cidades.add(new Cidade(
                    r.path("name").asText(),
                    r.path("admin1").asText(null),
                    r.path("country").asText(null),
                    r.path("latitude").asDouble(),
                    r.path("longitude").asDouble(),
                    r.path("timezone").asText(null)));
        }
        return cidades;
    }

    /** Previsão real: dados por dia e por hora para os próximos 14 dias. */
    public JsonNode buscarPrevisao(double lat, double lon) {
        String url = UriComponentsBuilder.fromUriString(props.forecastUrl())
                .queryParam("latitude", coordenada(lat))
                .queryParam("longitude", coordenada(lon))
                .queryParam("hourly", "temperature_2m,apparent_temperature,precipitation_probability,precipitation,"
                        + "weather_code,wind_speed_10m,relative_humidity_2m")
                .queryParam("daily", "weather_code,temperature_2m_max,temperature_2m_min,"
                        + "precipitation_sum,precipitation_probability_max,wind_speed_10m_max")
                .queryParam("timezone", "auto")   // horários no fuso da cidade de destino
                .queryParam("forecast_days", DIAS_DE_PREVISAO)
                .build().encode().toUriString();
        return buscarJson(url, VALIDADE_PREVISAO);
    }

    /** Dados históricos observados entre duas datas (um ano do passado). */
    public JsonNode buscarHistorico(double lat, double lon, LocalDate inicio, LocalDate fim) {
        String url = UriComponentsBuilder.fromUriString(props.archiveUrl())
                .queryParam("latitude", coordenada(lat))
                .queryParam("longitude", coordenada(lon))
                .queryParam("start_date", inicio)
                .queryParam("end_date", fim)
                .queryParam("hourly", "temperature_2m,apparent_temperature,precipitation,weather_code,"
                        + "wind_speed_10m,relative_humidity_2m")
                .queryParam("daily", "weather_code,temperature_2m_max,temperature_2m_min,"
                        + "precipitation_sum,wind_speed_10m_max")
                .queryParam("timezone", "auto")
                .build().encode().toUriString();
        return buscarJson(url, VALIDADE_HISTORICO);
    }

    /** Arredonda para 2 casas (~1 km): cidades vizinhas reaproveitam o mesmo cache. */
    private static String coordenada(double valor) {
        return String.format(Locale.ROOT, "%.2f", valor);
    }

    /** Consulta o cache; se não houver, chama a API, guarda o resultado e devolve o JSON. */
    private JsonNode buscarJson(String url, Duration validade) {
        Optional<String> guardado = cache.buscar(url);
        String corpo;
        if (guardado.isPresent()) {
            corpo = guardado.get();
        } else {
            try {
                corpo = http.get().uri(URI.create(url)).retrieve().body(String.class);
            } catch (RestClientException e) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Não foi possível consultar o serviço de clima (Open-Meteo). Tente novamente em instantes.");
            }
            cache.salvar(url, corpo, validade);
        }
        try {
            return json.readTree(corpo);
        } catch (JsonProcessingException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Resposta inesperada do serviço de clima.");
        }
    }
}
