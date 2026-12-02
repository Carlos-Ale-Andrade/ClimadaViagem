package br.com.clima.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.clima.client.OpenMeteoClient;
import br.com.clima.dto.Cidade;
import br.com.clima.exception.ApiException;

/** Busca de cidades de destino: GET /api/cidades?nome=Lisboa */
@RestController
@RequestMapping("/api/cidades")
public class CidadeController {

    private final OpenMeteoClient openMeteo;

    public CidadeController(OpenMeteoClient openMeteo) {
        this.openMeteo = openMeteo;
    }

    @GetMapping
    public List<Cidade> buscar(@RequestParam String nome) {
        String termo = nome.trim();
        if (termo.length() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Digite pelo menos 2 letras para buscar a cidade.");
        }
        return openMeteo.buscarCidades(termo);
    }
}
