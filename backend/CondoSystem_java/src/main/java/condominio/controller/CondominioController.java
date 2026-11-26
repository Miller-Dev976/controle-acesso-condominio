package condominio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import condominio.api.Dtos.*;
import condominio.service.CondominioService;
import jakarta.validation.Valid;

/** Unidades e áreas comuns: todos consultam, só o SÍNDICO altera. */
@RestController
@RequestMapping("/api")
public class CondominioController {

    private final CondominioService service;

    public CondominioController(CondominioService service) {
        this.service = service;
    }

    @GetMapping("/unidades")
    public List<UnidadeResp> unidades() {
        return service.listarUnidades();
    }

    @PostMapping("/unidades")
    @PreAuthorize("hasRole('SINDICO')")
    @ResponseStatus(HttpStatus.CREATED)
    public UnidadeResp criarUnidade(@Valid @RequestBody UnidadeReq r) {
        return service.criarUnidade(r);
    }

    @GetMapping("/areas")
    public List<AreaResp> areas(@RequestParam(defaultValue = "true") boolean somenteAtivas) {
        return service.listarAreas(somenteAtivas);
    }

    @PostMapping("/areas")
    @PreAuthorize("hasRole('SINDICO')")
    @ResponseStatus(HttpStatus.CREATED)
    public AreaResp criarArea(@Valid @RequestBody AreaReq r) {
        return service.criarArea(r);
    }

    @PutMapping("/areas/{id}")
    @PreAuthorize("hasRole('SINDICO')")
    public void atualizarArea(@PathVariable long id, @Valid @RequestBody AreaReq r) {
        service.atualizarArea(id, r);
    }

    @PatchMapping("/areas/{id}/ativa")
    @PreAuthorize("hasRole('SINDICO')")
    public void ativa(@PathVariable long id, @RequestBody AtivoReq r) {
        service.definirAreaAtiva(id, r.ativo());
    }
}
