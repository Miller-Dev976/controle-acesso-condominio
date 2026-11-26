package condominio.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Objetos de entrada (Req) e saída (Resp) da API. */
public final class Dtos {
    private Dtos() {}

    private static final String CPF = "\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}";

    // ---- usuários ----
    public record CadastroMorador(
            @NotBlank String nome,
            @NotBlank @Pattern(regexp = CPF, message = "CPF deve estar no formato 000.000.000-00") String cpf,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "Senha deve ter ao menos 6 caracteres") String senha,
            @NotNull Long unidadeId) {}

    /** Cadastro feito pelo síndico (qualquer perfil). unidadeId só é exigido para MORADOR. */
    public record NovoUsuario(
            @NotBlank String nome,
            @NotBlank @Pattern(regexp = CPF, message = "CPF deve estar no formato 000.000.000-00") String cpf,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, message = "Senha deve ter ao menos 6 caracteres") String senha,
            @NotNull PerfilUsuario perfil,
            Long unidadeId) {}

    public record UsuarioResp(long id, String nome, String cpf, String email, String perfil, boolean ativo,
                              Long unidadeId, String unidade, BigDecimal taxaPendente) {}

    /** Edição de dados cadastrais (sem senha e sem perfil). unidadeId só vale para MORADOR. */
    public record EdicaoUsuario(
            @NotBlank String nome,
            @NotBlank @Pattern(regexp = CPF, message = "CPF deve estar no formato 000.000.000-00") String cpf,
            @NotBlank @Email String email,
            Long unidadeId) {}

    public record AtivoReq(boolean ativo) {}

    public record ValorReq(@NotNull @Positive BigDecimal valor) {}

    // ---- estrutura do condomínio ----
    public record UnidadeReq(@NotBlank String numero) {}
    public record UnidadeResp(long id, String numero) {}

    public record AreaReq(@NotBlank String nome, @Positive int capacidade, String descricao) {}
    public record AreaResp(long id, String nome, int capacidade, String descricao, boolean ativa) {}

    // ---- reservas ----
    public record ReservaReq(@NotNull Long areaId, @NotNull LocalDateTime inicio, @NotNull LocalDateTime fim,
                             Integer numeroConvidados) {}

    public record ReservaResp(long id, long moradorId, String morador, String unidade, long areaId, String area,
                              LocalDateTime inicio, LocalDateTime fim, String status, Integer numeroConvidados) {}

    // ---- portaria ----
    public record AcessoReq(@NotBlank String nomeVisitante, String documento, @NotNull Long unidadeId, Long reservaId) {}

    public record AcessoResp(long id, String nomeVisitante, String documento, long unidadeId, String unidade,
                             Long reservaId, LocalDateTime entrada, LocalDateTime saida, String porteiro) {}
}
