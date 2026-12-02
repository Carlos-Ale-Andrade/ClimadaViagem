package br.com.clima.controller;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint simples para verificar se a API está no ar.
 * Útil para o Docker e para testar rapidamente: GET /api/status
 */
@RestController
@RequestMapping("/api/status")
public class StatusController {

    @GetMapping
    public Map<String, Object> status() {
        return Map.of(
                "status", "ok",
                "horario", OffsetDateTime.now().toString());
    }
}
