package condominio.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import condominio.api.Dtos.*;
import condominio.service.ReservaService;
import condominio.service.UsuarioService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservaService reservas;
    private final UsuarioService usuarios;

    public ReservaController(ReservaService reservas, UsuarioService usuarios) {
        this.reservas = reservas;
        this.usuarios = usuarios;
    }

    /** MORADOR cria a própria reserva (nasce SOLICITADA). */
    @PostMapping
    @PreAuthorize("hasRole('MORADOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResp reservar(@Valid @RequestBody ReservaReq r, Authentication auth) {
        return reservas.reservar(usuarios.buscarPorEmail(auth.getName()).id(), r);
    }

    /** MORADOR vê só as suas reservas. */
    @GetMapping("/minhas")
    @PreAuthorize("hasRole('MORADOR')")
    public List<ReservaResp> minhas(Authentication auth) {
        return reservas.listar(usuarios.buscarPorEmail(auth.getName()).id(), null, null);
    }

    /** SÍNDICO e PORTEIRO veem todas (filtro opcional por data e status). */
    @GetMapping
    @PreAuthorize("hasAnyRole('SINDICO','PORTEIRO')")
    public List<ReservaResp> todas(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                   @RequestParam(required = false) String status) {
        return reservas.listar(null, data, status);
    }

    /** Disponibilidade pública (para qualquer logado): reservas ativas de uma área em um dia. */
    @GetMapping("/area/{areaId}")
    public List<ReservaResp> daArea(@PathVariable long areaId,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return reservas.listar(null, data, null).stream()
                .filter(r -> r.areaId() == areaId && !"CANCELADA".equals(r.status()))
                .map(r -> new ReservaResp(r.id(), 0, null, null, r.areaId(), r.area(), r.inicio(), r.fim(), r.status(), null))
                .toList();
    }

    @PatchMapping("/{id}/confirmar")
    @PreAuthorize("hasRole('SINDICO')")
    public ReservaResp confirmar(@PathVariable long id) {
        return reservas.confirmar(id);
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('MORADOR','SINDICO')")
    public ReservaResp cancelar(@PathVariable long id, Authentication auth) {
        boolean sindico = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SINDICO"));
        return reservas.cancelar(id, usuarios.buscarPorEmail(auth.getName()).id(), sindico);
    }
}
