package br.com.clima.util;

/**
 * Converte o "weather_code" (padrão WMO usado pelo Open-Meteo) em texto e emoji.
 * Tabela oficial: https://open-meteo.com/en/docs (seção "WMO Weather interpretation codes").
 */
public final class CodigoTempo {

    public record Descricao(String texto, String icone) {
    }

    private CodigoTempo() {
    }

    public static Descricao descrever(int codigo) {
        return switch (codigo) {
            case 0 -> new Descricao("Céu limpo", "☀️");
            case 1 -> new Descricao("Predominantemente limpo", "🌤️");
            case 2 -> new Descricao("Parcialmente nublado", "⛅");
            case 3 -> new Descricao("Nublado", "☁️");
            case 45, 48 -> new Descricao("Neblina", "🌫️");
            case 51, 53, 55 -> new Descricao("Garoa", "🌦️");
            case 56, 57 -> new Descricao("Garoa congelante", "🌧️");
            case 61 -> new Descricao("Chuva fraca", "🌦️");
            case 63 -> new Descricao("Chuva moderada", "🌧️");
            case 65 -> new Descricao("Chuva forte", "🌧️");
            case 66, 67 -> new Descricao("Chuva congelante", "🌧️");
            case 71, 73, 75, 77 -> new Descricao("Neve", "❄️");
            case 80 -> new Descricao("Pancadas de chuva fracas", "🌦️");
            case 81 -> new Descricao("Pancadas de chuva", "🌧️");
            case 82 -> new Descricao("Pancadas de chuva fortes", "🌧️");
            case 85, 86 -> new Descricao("Pancadas de neve", "❄️");
            case 95 -> new Descricao("Trovoada", "⛈️");
            case 96, 99 -> new Descricao("Trovoada com granizo", "⛈️");
            default -> new Descricao("Condição desconhecida", "🌡️");
        };
    }
}
