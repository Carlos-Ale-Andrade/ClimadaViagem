package br.com.clima.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Teste de integração: sobe o Spring de verdade com um SQLite em memória
 * e chama os endpoints de viagens.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite::memory:")
@AutoConfigureMockMvc
class ViagemControllerTest {

    @Autowired
    MockMvc mvc;

    private String corpo(LocalDate chegada, int dias) {
        return """
                {"cidade":"Lisboa","regiao":"Lisboa","pais":"Portugal","latitude":38.7,"longitude":-9.1,
                 "fusoHorario":"UTC","dataChegada":"%s","horaChegada":14,"dias":%d}
                """.formatted(chegada, dias);
    }

    @Test
    void salvaListaEExcluiViagem() throws Exception {
        mvc.perform(post("/api/viagens").contentType(MediaType.APPLICATION_JSON)
                .content(corpo(LocalDate.now().plusDays(30), 4)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.cidade").value("Lisboa"));

        mvc.perform(get("/api/viagens"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].dias").value(4));

        mvc.perform(delete("/api/viagens/1")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/viagens/1")).andExpect(status().isNotFound());
    }

    @Test
    void recusaViagemComDadosInvalidos() throws Exception {
        mvc.perform(post("/api/viagens").contentType(MediaType.APPLICATION_JSON)
                .content(corpo(LocalDate.now().plusDays(30), 99)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void recusaChegadaNoPassado() throws Exception {
        mvc.perform(post("/api/viagens").contentType(MediaType.APPLICATION_JSON)
                .content(corpo(LocalDate.now().minusDays(5), 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("A data de chegada não pode estar no passado."));
    }

    @Test
    void statusRespondeOk() throws Exception {
        mvc.perform(get("/api/status")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ok"));
    }
}
