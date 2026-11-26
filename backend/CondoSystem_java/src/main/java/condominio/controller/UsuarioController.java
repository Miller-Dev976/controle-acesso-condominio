package condominio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import condominio.api.Dtos.*;
import condominio.api.PerfilUsuario;
import condominio.service.UsuarioService;
import jakarta.validation.Valid;

/** Gestão de usuários e taxas — exclusivo do SÍNDICO (porteiro só consulta moradores). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SINDICO','PORTEIRO')")
    public List<UsuarioResp> listar(@RequestParam(required = false) PerfilUsuario perfil,
                                    @RequestParam(defaultValue = "false") boolean inadimplentes,
                                    org.springframework.security.core.Authentication auth) {
        boolean sindico = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SINDICO"));
        // porteiro enxerga apenas moradores (sem dados de outros funcionários)
        return service.listar(sindico ? perfil : PerfilUsuario.MORADOR, inadimplentes);
    }

    @PostMapping
    @PreAuthorize("hasRole('SINDICO')")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResp cadastrar(@Valid @RequestBody NovoUsuario n) {
        return service.cadastrar(n);
    }

    /** Edita nome, CPF, e-mail e (para morador) a unidade. */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResp editar(@PathVariable long id, @Valid @RequestBody EdicaoUsuario e) {
        return service.editar(id, e);
    }

    /** Aprova (ativo=true) ou bloqueia (ativo=false) um usuário. */
    @PatchMapping("/{id}/ativo")
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResp ativo(@PathVariable long id, @RequestBody AtivoReq r) {
        service.definirAtivo(id, r.ativo());
        return service.buscar(id);
    }

    /** Lança taxa: o morador passa a ser inadimplente. */
    @PostMapping("/{id}/taxa")
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResp lancarTaxa(@PathVariable long id, @Valid @RequestBody ValorReq r) {
        return service.lancarTaxa(id, r.valor());
    }

    @PostMapping("/{id}/quitar")
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResp quitar(@PathVariable long id, @Valid @RequestBody ValorReq r) {
        return service.quitar(id, r.valor());
    }
}
