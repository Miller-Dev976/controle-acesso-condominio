package condominio.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import condominio.api.Dtos.*;

/** Regras de AreaComum.reservar() e Reserva.confirmar()/cancelar(), aplicadas sobre o banco. */
@Service
public class ReservaService extends BaseService {

    private static final String SELECT = """
        SELECT r.id, r.morador_id, u.nome AS morador, un.numero AS unidade,
               a.id AS area_id, a.nome AS area, r.inicio, r.fim, r.status, r.numero_convidados
          FROM reserva r
          JOIN usuario u    ON u.id = r.morador_id
          JOIN morador m    ON m.usuario_id = r.morador_id
          JOIN unidade un   ON un.id = m.unidade_id
          JOIN area_comum a ON a.id = r.area_comum_id
        """;

    private static final RowMapper<ReservaResp> MAPPER = (rs, i) -> new ReservaResp(
            rs.getLong("id"), rs.getLong("morador_id"), rs.getString("morador"), rs.getString("unidade"),
            rs.getLong("area_id"), rs.getString("area"),
            rs.getObject("inicio", LocalDateTime.class), rs.getObject("fim", LocalDateTime.class),
            rs.getString("status"), rs.getObject("numero_convidados", Integer.class));

    public ReservaService(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Transactional
    public ReservaResp reservar(long moradorId, ReservaReq r) {
        if (r.inicio() == null || r.fim() == null || !r.fim().isAfter(r.inicio())) {
            throw new IllegalArgumentException("Período da reserva é inválido.");
        }
        if (!r.inicio().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("A reserva deve começar em um horário futuro.");
        }
        // trava a área para que duas reservas simultâneas não passem pela checagem de conflito
        List<Integer> cap = jdbc.query(
            "SELECT capacidade FROM area_comum WHERE id = ? AND ativa = 1 FOR UPDATE",
            (rs, i) -> rs.getInt(1), r.areaId());
        if (cap.isEmpty()) {
            throw new NoSuchElementException("Área comum não encontrada ou inativa.");
        }
        if (r.numeroConvidados() != null && (r.numeroConvidados() < 0 || r.numeroConvidados() > cap.get(0))) {
            throw new IllegalArgumentException("Número de convidados excede a capacidade (" + cap.get(0) + ").");
        }
        // Morador.podeReservar() / MoradorInadimplente.podeReservar()
        List<BigDecimal> taxa = jdbc.query("SELECT taxa_pendente FROM morador WHERE usuario_id = ?",
                (rs, i) -> rs.getBigDecimal(1), moradorId);
        if (taxa.isEmpty()) {
            throw new IllegalArgumentException("Somente moradores podem reservar áreas comuns.");
        }
        if (taxa.get(0).signum() > 0) {
            throw new IllegalStateException("Morador com taxa pendente de R$ " + taxa.get(0) + " está impedido de reservar áreas comuns.");
        }
        // AreaComum.estaDisponivel() / Reserva.conflitaCom()
        Integer conflitos = jdbc.queryForObject(
            "SELECT COUNT(*) FROM reserva WHERE area_comum_id = ? AND status <> 'CANCELADA' AND inicio < ? AND ? < fim",
            Integer.class, r.areaId(), r.fim(), r.inicio());
        if (conflitos != null && conflitos > 0) {
            throw new IllegalStateException("Área comum já reservada nesse período.");
        }
        long id = insertId(
            "INSERT INTO reserva (morador_id, area_comum_id, inicio, fim, numero_convidados) VALUES (?,?,?,?,?)",
            moradorId, r.areaId(), r.inicio(), r.fim(), r.numeroConvidados());
        return buscar(id);
    }

    public ReservaResp buscar(long id) {
        List<ReservaResp> l = jdbc.query(SELECT + " WHERE r.id = ?", MAPPER, id);
        if (l.isEmpty()) throw new NoSuchElementException("Reserva não encontrada.");
        return l.get(0);
    }

    /** Filtros opcionais: morador, data (qualquer reserva que toque o dia) e status. */
    public List<ReservaResp> listar(Long moradorId, LocalDate data, String status) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (moradorId != null) {
            sql.append(" AND r.morador_id = ?");
            args.add(moradorId);
        }
        if (data != null) {
            sql.append(" AND r.inicio < ? AND r.fim > ?");
            args.add(data.plusDays(1).atStartOfDay());
            args.add(data.atStartOfDay());
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND r.status = ?");
            args.add(status.toUpperCase());
        }
        sql.append(" ORDER BY r.inicio");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    @Transactional
    public ReservaResp confirmar(long id) {
        String status = statusTravado(id);
        if (!"SOLICITADA".equals(status)) {
            throw new IllegalStateException("Só é possível confirmar uma reserva solicitada.");
        }
        jdbc.update("UPDATE reserva SET status = 'CONFIRMADA' WHERE id = ?", id);
        return buscar(id);
    }

    /** O morador só cancela a própria reserva; o síndico cancela qualquer uma. */
    @Transactional
    public ReservaResp cancelar(long id, long solicitanteId, boolean sindico) {
        String status = statusTravado(id);
        Long dono = jdbc.queryForObject("SELECT morador_id FROM reserva WHERE id = ?", Long.class, id);
        if (!sindico && (dono == null || dono != solicitanteId)) {
            throw new AccessDeniedException("Reserva de outro morador.");
        }
        if ("CANCELADA".equals(status)) {
            throw new IllegalStateException("Reserva já está cancelada.");
        }
        jdbc.update("UPDATE reserva SET status = 'CANCELADA' WHERE id = ?", id);
        return buscar(id);
    }

    private String statusTravado(long id) {
        List<String> l = jdbc.query("SELECT status FROM reserva WHERE id = ? FOR UPDATE", (rs, i) -> rs.getString(1), id);
        if (l.isEmpty()) throw new NoSuchElementException("Reserva não encontrada.");
        return l.get(0);
    }
}
