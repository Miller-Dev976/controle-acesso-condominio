package condominio.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import condominio.api.Dtos.*;
import condominio.service.CondominioService;
import condominio.service.UsuarioService;
import jakarta.validation.Valid;

/** Login (verificado pelo próprio Basic Auth) e cadastro público de morador. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final UsuarioService usuarios;
    private final CondominioService condominio;

    public AuthController(UsuarioService usuarios, CondominioService condominio) {
        this.usuarios = usuarios;
        this.condominio = condominio;
    }

    /** Devolve quem está logado e o perfil (a tela usa isso para montar o menu). */
    @GetMapping("/auth/me")
    public UsuarioResp me(Authentication auth) {
        return usuarios.buscarPorEmail(auth.getName());
    }

    /** Cadastro de morador: fica inativo até o síndico aprovar. */
    @PostMapping("/cadastro/morador")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResp cadastro(@Valid @RequestBody CadastroMorador c) {
        return usuarios.cadastrarMorador(c);
    }

    /** Lista pública de unidades, necessária para a tela de cadastro. */
    @GetMapping("/unidades/publicas")
    public List<UnidadeResp> unidadesPublicas() {
        return condominio.listarUnidades();
    }
}
