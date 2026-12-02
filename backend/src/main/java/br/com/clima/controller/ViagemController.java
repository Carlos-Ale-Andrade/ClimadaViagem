package br.com.clima.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.clima.dto.ViagemRequest;
import br.com.clima.exception.ApiException;
import br.com.clima.model.Viagem;
import br.com.clima.repository.ViagemRepository;
import br.com.clima.util.PeriodoViagem;
import jakarta.validation.Valid;

/**
 * CRUD das viagens salvas:
 *   GET    /api/viagens        lista
 *   POST   /api/viagens        salva uma nova
 *   DELETE /api/viagens/{id}   exclui
 */
@RestController
@RequestMapping("/api/viagens")
public class ViagemController {

    private final ViagemRepository repositorio;

    public ViagemController(ViagemRepository repositorio) {
        this.repositorio = repositorio;
    }

    @GetMapping
    public List<Viagem> listar() {
        return repositorio.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Viagem salvar(@Valid @RequestBody ViagemRequest r) {
        // Mesmas regras de período usadas na consulta de clima
        PeriodoViagem.validar(r.dataChegada(), r.horaChegada(), r.dias(), r.fusoHorario());
        return repositorio.salvar(new Viagem(null, r.cidade().trim(), r.regiao(), r.pais(),
                r.latitude(), r.longitude(), r.fusoHorario(),
                r.dataChegada(), r.horaChegada(), r.dias(), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable long id) {
        if (!repositorio.excluir(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Viagem não encontrada.");
        }
        return ResponseEntity.noContent().build();
    }
}
