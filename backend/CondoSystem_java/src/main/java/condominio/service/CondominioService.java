package condominio.service;

import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import condominio.api.Dtos.*;

/** Unidades e áreas comuns. */
@Service
public class CondominioService extends BaseService {

    public CondominioService(JdbcTemplate jdbc) {
        super(jdbc);
    }

    // ---- unidades ----
    public List<UnidadeResp> listarUnidades() {
        return jdbc.query("SELECT id, numero FROM unidade ORDER BY numero",
                (rs, i) -> new UnidadeResp(rs.getLong("id"), rs.getString("numero")));
    }

    public UnidadeResp criarUnidade(UnidadeReq r) {
        if (r.numero() == null || r.numero().isBlank()) {
            throw new IllegalArgumentException("Número da unidade é obrigatório.");
        }
        long id = insertId("INSERT INTO unidade (numero) VALUES (?)", r.numero().trim());
        return new UnidadeResp(id, r.numero().trim());
    }

    // ---- áreas comuns ----
    public List<AreaResp> listarAreas(boolean somenteAtivas) {
        return jdbc.query("SELECT id, nome, capacidade, descricao, ativa FROM area_comum"
                + (somenteAtivas ? " WHERE ativa = 1" : "") + " ORDER BY nome",
            (rs, i) -> new AreaResp(rs.getLong("id"), rs.getString("nome"), rs.getInt("capacidade"),
                    rs.getString("descricao"), rs.getBoolean("ativa")));
    }

    public AreaResp criarArea(AreaReq r) {
        if (r.capacidade() <= 0) throw new IllegalArgumentException("Capacidade deve ser maior que zero.");
        long id = insertId("INSERT INTO area_comum (nome, capacidade, descricao) VALUES (?,?,?)",
                r.nome().trim(), r.capacidade(), r.descricao());
        return new AreaResp(id, r.nome().trim(), r.capacidade(), r.descricao(), true);
    }

    public void atualizarArea(long id, AreaReq r) {
        if (r.capacidade() <= 0) throw new IllegalArgumentException("Capacidade deve ser maior que zero.");
        if (jdbc.update("UPDATE area_comum SET nome=?, capacidade=?, descricao=? WHERE id=?",
                r.nome().trim(), r.capacidade(), r.descricao(), id) == 0) {
            throw new NoSuchElementException("Área comum não encontrada.");
        }
    }

    public void definirAreaAtiva(long id, boolean ativa) {
        if (jdbc.update("UPDATE area_comum SET ativa = ? WHERE id = ?", ativa, id) == 0) {
            throw new NoSuchElementException("Área comum não encontrada.");
        }
    }
}
