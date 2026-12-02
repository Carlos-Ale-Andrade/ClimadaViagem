package br.com.clima.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.clima.dto.ClimaResponse;
import br.com.clima.service.ClimaService;

/**
 * Consulta do clima da viagem.
 * Exemplo: GET /api/clima?lat=38.72&lon=-9.14&fuso=Europe/Lisbon&chegada=2026-12-10&hora=15&dias=5
 */
@RestController
@RequestMapping("/api/clima")
public class ClimaController {

    private final ClimaService service;

    public ClimaController(ClimaService service) {
        this.service = service;
    }

    @GetMapping
    public ClimaResponse consultar(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(required = false) String fuso,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate chegada,
            @RequestParam(defaultValue = "12") int hora,
            @RequestParam int dias) {
        return service.consultar(lat, lon, fuso, chegada, hora, dias);
    }
}
