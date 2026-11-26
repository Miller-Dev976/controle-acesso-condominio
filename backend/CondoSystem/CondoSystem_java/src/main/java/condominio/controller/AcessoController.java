package condominio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import condominio.api.Dtos.*;
import condominio.service.AcessoService;
import condominio.service.UsuarioService;
import jakarta.validation.Valid;

/** Portaria: o PORTEIRO registra entradas/saídas; o SÍNDICO apenas consulta. */
@RestController
@RequestMapping("/api/acessos")
public class AcessoController {

    private final AcessoService acessos;
    private final UsuarioService usuarios;

    public AcessoController(AcessoService acessos, UsuarioService usuarios) {
        this.acessos = acessos;
        this.usuarios = usuarios;
    }

    @PostMapping
    @PreAuthorize("hasRole('PORTEIRO')")
    @ResponseStatus(HttpStatus.CREATED)
    public AcessoResp entrada(@Valid @RequestBody AcessoReq r, Authentication auth) {
        return acessos.registrarEntrada(usuarios.buscarPorEmail(auth.getName()).id(), r);
    }

    @PatchMapping("/{id}/saida")
    @PreAuthorize("hasRole('PORTEIRO')")
    public AcessoResp saida(@PathVariable long id) {
        return acessos.registrarSaida(id);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('PORTEIRO','SINDICO')")
    public List<AcessoResp> listar(@RequestParam(defaultValue = "false") boolean somenteAbertos) {
        return acessos.listar(somenteAbertos);
    }
}
