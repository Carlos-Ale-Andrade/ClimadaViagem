package br.com.clima.repository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Cache simples em SQLite para as respostas da API Open-Meteo.
 * Cada registro tem uma data de expiração: depois dela o valor é ignorado
 * e a API é consultada de novo.
 */
@Repository
public class CacheRepository {

    private final JdbcTemplate jdbc;

    public CacheRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Busca um JSON ainda válido (não expirado) para a chave informada. */
    public Optional<String> buscar(String chave) {
        long agora = Instant.now().getEpochSecond();
        List<String> resultado = jdbc.queryForList(
                "SELECT json FROM cache_api WHERE chave = ? AND expira_em > ?",
                String.class, chave, agora);
        return resultado.stream().findFirst();
    }

    /** Guarda (ou substitui) um JSON no cache por um tempo de validade. */
    public void salvar(String chave, String json, Duration validade) {
        long expiraEm = Instant.now().plus(validade).getEpochSecond();
        jdbc.update("""
                INSERT INTO cache_api (chave, json, expira_em) VALUES (?, ?, ?)
                ON CONFLICT(chave) DO UPDATE SET json = excluded.json, expira_em = excluded.expira_em
                """, chave, json, expiraEm);
    }

    /** Apaga registros vencidos para o arquivo do banco não crescer à toa. */
    public int limparExpirados() {
        return jdbc.update("DELETE FROM cache_api WHERE expira_em <= ?", Instant.now().getEpochSecond());
    }
}
