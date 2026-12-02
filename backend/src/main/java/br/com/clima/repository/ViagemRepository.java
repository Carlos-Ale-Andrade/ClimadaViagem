package br.com.clima.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import br.com.clima.model.Viagem;

/**
 * Acesso à tabela "viagem" usando SQL direto com JdbcTemplate.
 * Os "?" são parâmetros: o JDBC substitui os valores com segurança
 * (isso evita SQL Injection).
 */
@Repository
public class ViagemRepository {

    private final JdbcTemplate jdbc;

    public ViagemRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Lista as viagens, das mais próximas para as mais distantes. */
    public List<Viagem> listar() {
        return jdbc.query(
                "SELECT * FROM viagem ORDER BY data_chegada, id",
                this::converterLinha);
    }

    /** Insere uma viagem e devolve ela já com o id gerado pelo banco. */
    public Viagem salvar(Viagem v) {
        String criadoEm = OffsetDateTime.now().toString();
        GeneratedKeyHolder chave = new GeneratedKeyHolder();

        jdbc.update(conexao -> {
            var sql = conexao.prepareStatement("""
                    INSERT INTO viagem
                        (cidade, regiao, pais, latitude, longitude, fuso_horario,
                         data_chegada, hora_chegada, dias, criado_em)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[] { "id" });
            sql.setString(1, v.cidade());
            sql.setString(2, v.regiao());
            sql.setString(3, v.pais());
            sql.setDouble(4, v.latitude());
            sql.setDouble(5, v.longitude());
            sql.setString(6, v.fusoHorario());
            sql.setString(7, v.dataChegada().toString());
            sql.setInt(8, v.horaChegada());
            sql.setInt(9, v.dias());
            sql.setString(10, criadoEm);
            return sql;
        }, chave);

        long id = chave.getKey().longValue();
        return new Viagem(id, v.cidade(), v.regiao(), v.pais(), v.latitude(), v.longitude(),
                v.fusoHorario(), v.dataChegada(), v.horaChegada(), v.dias(), criadoEm);
    }

    /** Remove uma viagem. Retorna true se alguma linha foi apagada. */
    public boolean excluir(long id) {
        return jdbc.update("DELETE FROM viagem WHERE id = ?", id) > 0;
    }

    /** Converte uma linha do banco (ResultSet) em um objeto Viagem. */
    private Viagem converterLinha(ResultSet rs, int numeroLinha) throws SQLException {
        return new Viagem(
                rs.getLong("id"),
                rs.getString("cidade"),
                rs.getString("regiao"),
                rs.getString("pais"),
                rs.getDouble("latitude"),
                rs.getDouble("longitude"),
                rs.getString("fuso_horario"),
                LocalDate.parse(rs.getString("data_chegada")),
                rs.getInt("hora_chegada"),
                rs.getInt("dias"),
                rs.getString("criado_em"));
    }
}
