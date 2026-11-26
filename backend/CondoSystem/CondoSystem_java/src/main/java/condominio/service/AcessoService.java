package condominio.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import condominio.api.Dtos.*;

/** Portaria: entrada e saída de visitantes. */
@Service
public class AcessoService extends BaseService {

    private static final String SELECT = """
        SELECT a.id, a.nome_visitante, a.documento, a.unidade_id, un.numero AS unidade,
               a.reserva_id, a.entrada, a.saida, p.nome AS porteiro
          FROM registro_acesso a
          JOIN unidade un ON un.id = a.unidade_id
          JOIN usuario p  ON p.id = a.porteiro_id
        """;

    private static final RowMapper<AcessoResp> MAPPER = (rs, i) -> new AcessoResp(
            rs.getLong("id"), rs.getString("nome_visitante"), rs.getString("documento"),
            rs.getLong("unidade_id"), rs.getString("unidade"), rs.getObject("reserva_id", Long.class),
            rs.getObject("entrada", LocalDateTime.class), rs.getObject("saida", LocalDateTime.class),
            rs.getString("porteiro"));

    public AcessoService(JdbcTemplate jdbc) {
        super(jdbc);
    }

    public AcessoResp registrarEntrada(long porteiroId, AcessoReq r) {
        Integer un = jdbc.queryForObject("SELECT COUNT(*) FROM unidade WHERE id = ?", Integer.class, r.unidadeId());
        if (un == null || un == 0) throw new NoSuchElementException("Unidade não encontrada.");

        if (r.reservaId() != null) {
            // convidado de reserva: a reserva precisa estar CONFIRMADA e ser da unidade informada
            List<String> l = jdbc.query("""
                SELECT r.status FROM reserva r JOIN morador m ON m.usuario_id = r.morador_id
                 WHERE r.id = ? AND m.unidade_id = ?""", (rs, i) -> rs.getString(1), r.reservaId(), r.unidadeId());
            if (l.isEmpty()) throw new NoSuchElementException("Reserva não encontrada para esta unidade.");
            if (!"CONFIRMADA".equals(l.get(0))) {
                throw new IllegalStateException("A reserva ainda não foi confirmada pelo síndico.");
            }
        }
        long id = insertId(
            "INSERT INTO registro_acesso (nome_visitante, documento, unidade_id, reserva_id, porteiro_id) VALUES (?,?,?,?,?)",
            r.nomeVisitante().trim(), r.documento(), r.unidadeId(), r.reservaId(), porteiroId);
        return jdbc.query(SELECT + " WHERE a.id = ?", MAPPER, id).get(0);
    }

    public AcessoResp registrarSaida(long id) {
        if (jdbc.update("UPDATE registro_acesso SET saida = NOW() WHERE id = ? AND saida IS NULL", id) == 0) {
            throw new IllegalStateException("Acesso não encontrado ou saída já registrada.");
        }
        return jdbc.query(SELECT + " WHERE a.id = ?", MAPPER, id).get(0);
    }

    public List<AcessoResp> listar(boolean somenteAbertos) {
        return jdbc.query(SELECT + (somenteAbertos ? " WHERE a.saida IS NULL" : "") + " ORDER BY a.entrada DESC LIMIT 200", MAPPER);
    }
}
