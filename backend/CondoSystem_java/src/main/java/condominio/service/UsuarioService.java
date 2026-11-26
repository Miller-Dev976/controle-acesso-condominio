package condominio.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import condominio.api.Dtos.*;
import condominio.api.PerfilUsuario;

@Service
public class UsuarioService extends BaseService {

    private static final String SELECT = """
        SELECT u.id, u.nome, u.cpf, u.email, u.perfil, u.ativo,
               m.unidade_id, un.numero AS unidade, m.taxa_pendente
          FROM usuario u
          LEFT JOIN morador m  ON m.usuario_id = u.id
          LEFT JOIN unidade un ON un.id = m.unidade_id
        """;

    private static final RowMapper<UsuarioResp> MAPPER = (rs, i) -> new UsuarioResp(
            rs.getLong("id"), rs.getString("nome"), rs.getString("cpf"), rs.getString("email"),
            rs.getString("perfil"), rs.getBoolean("ativo"),
            rs.getObject("unidade_id", Long.class), rs.getString("unidade"),
            rs.getBigDecimal("taxa_pendente"));

    private final PasswordEncoder encoder;

    public UsuarioService(JdbcTemplate jdbc, PasswordEncoder encoder) {
        super(jdbc);
        this.encoder = encoder;
    }

    /** Auto-cadastro público: o morador nasce INATIVO até o síndico aprovar. */
    @Transactional
    public UsuarioResp cadastrarMorador(CadastroMorador c) {
        long id = criar(c.nome(), c.cpf(), c.email(), c.senha(), PerfilUsuario.MORADOR, c.unidadeId(), false);
        return buscar(id);
    }

    /** Cadastro feito pelo síndico (MORADOR, PORTEIRO ou SINDICO) — já nasce ativo. */
    @Transactional
    public UsuarioResp cadastrar(NovoUsuario n) {
        long id = criar(n.nome(), n.cpf(), n.email(), n.senha(), n.perfil(), n.unidadeId(), true);
        return buscar(id);
    }

    private long criar(String nome, String cpf, String email, String senha,
                       PerfilUsuario perfil, Long unidadeId, boolean ativo) {
        if (perfil == PerfilUsuario.MORADOR && unidadeId == null) {
            throw new IllegalArgumentException("Morador precisa pertencer a uma unidade.");
        }
        if (perfil == PerfilUsuario.MORADOR) {
            Integer existe = jdbc.queryForObject("SELECT COUNT(*) FROM unidade WHERE id = ?", Integer.class, unidadeId);
            if (existe == null || existe == 0) {
                throw new NoSuchElementException("Unidade não encontrada.");
            }
        }
        long id = insertId(
            "INSERT INTO usuario (nome, cpf, email, senha_hash, perfil, ativo) VALUES (?,?,?,?,?,?)",
            nome.trim(), cpf, email.trim().toLowerCase(), encoder.encode(senha), perfil.name(), ativo);
        if (perfil == PerfilUsuario.MORADOR) {
            jdbc.update("INSERT INTO morador (usuario_id, unidade_id) VALUES (?, ?)", id, unidadeId);
        }
        return id;
    }

    public UsuarioResp buscar(long id) {
        List<UsuarioResp> l = jdbc.query(SELECT + " WHERE u.id = ?", MAPPER, id);
        if (l.isEmpty()) throw new NoSuchElementException("Usuário não encontrado.");
        return l.get(0);
    }

    public UsuarioResp buscarPorEmail(String email) {
        List<UsuarioResp> l = jdbc.query(SELECT + " WHERE u.email = ?", MAPPER, email);
        if (l.isEmpty()) throw new NoSuchElementException("Usuário não encontrado.");
        return l.get(0);
    }

    /** Lista usuários; perfil e somenteInadimplentes são filtros opcionais. */
    public List<UsuarioResp> listar(PerfilUsuario perfil, boolean somenteInadimplentes) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        java.util.ArrayList<Object> args = new java.util.ArrayList<>();
        if (perfil != null) {
            sql.append(" AND u.perfil = ?");
            args.add(perfil.name());
        }
        if (somenteInadimplentes) {
            sql.append(" AND m.taxa_pendente > 0");
        }
        sql.append(" ORDER BY u.nome");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    @Transactional
    public UsuarioResp editar(long id, EdicaoUsuario e) {
        UsuarioResp atual = buscar(id);
        boolean morador = PerfilUsuario.MORADOR.name().equals(atual.perfil());
        if (morador) {
            if (e.unidadeId() == null) {
                throw new IllegalArgumentException("Morador precisa pertencer a uma unidade.");
            }
            Integer existe = jdbc.queryForObject("SELECT COUNT(*) FROM unidade WHERE id = ?", Integer.class, e.unidadeId());
            if (existe == null || existe == 0) {
                throw new NoSuchElementException("Unidade não encontrada.");
            }
        }
        jdbc.update("UPDATE usuario SET nome = ?, cpf = ?, email = ? WHERE id = ?",
                e.nome().trim(), e.cpf(), e.email().trim().toLowerCase(), id);
        if (morador) {
            jdbc.update("UPDATE morador SET unidade_id = ? WHERE usuario_id = ?", e.unidadeId(), id);
        }
        return buscar(id);
    }

    public void definirAtivo(long id, boolean ativo) {
        if (jdbc.update("UPDATE usuario SET ativo = ? WHERE id = ?", ativo, id) == 0) {
            throw new NoSuchElementException("Usuário não encontrado.");
        }
    }

    /** Lança uma nova taxa: o morador passa a ser inadimplente (MoradorInadimplente). */
    public UsuarioResp lancarTaxa(long moradorId, BigDecimal valor) {
        if (jdbc.update("UPDATE morador SET taxa_pendente = taxa_pendente + ? WHERE usuario_id = ?", valor, moradorId) == 0) {
            throw new NoSuchElementException("Morador não encontrado.");
        }
        return buscar(moradorId);
    }

    /** Mesma regra de MoradorInadimplente.quitar(): nunca fica negativo. */
    public UsuarioResp quitar(long moradorId, BigDecimal valor) {
        if (jdbc.update("UPDATE morador SET taxa_pendente = GREATEST(0, taxa_pendente - ?) WHERE usuario_id = ?",
                valor, moradorId) == 0) {
            throw new NoSuchElementException("Morador não encontrado.");
        }
        return buscar(moradorId);
    }
}
