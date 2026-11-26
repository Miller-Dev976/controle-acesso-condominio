/*
 * Felipe | JS | Página histórico (frontend/pages/historico.html)
 * Carregar depois do js/api.js.
 *
 * Dados vêm do backend: GET /api/acessos (porteiro e síndico)
 *   [{ id, nomeVisitante, documento, unidadeId, unidade, reservaId, entrada, saida, porteiro }]
 * Cada registro de acesso vira até dois eventos na tela: ENTRADA (entrada) e SAIDA (saida, se houver).
 * Obs.: o backend devolve os 200 registros mais recentes.
 */

// ================= Felipe | JS | Login e perfil =================
protegerPagina(["SINDICO", "PORTEIRO"]);

// ================= Felipe | JS | Dados =================
let eventos = [];

// registro_acesso -> eventos { id, dataHora, visitante, unidade, tipo, operador }
function paraEventos(acessos) {
    const lista = [];
    acessos.forEach(a => {
        lista.push({ id: `${a.id}-E`, dataHora: a.entrada, visitante: a.nomeVisitante, unidade: a.unidade, tipo: "ENTRADA", operador: a.porteiro });
        if (a.saida) {
            lista.push({ id: `${a.id}-S`, dataHora: a.saida, visitante: a.nomeVisitante, unidade: a.unidade, tipo: "SAIDA", operador: a.porteiro });
        }
    });
    return lista;
}

// ================= Felipe | JS | Página: histórico =================
const tabela = document.getElementById("tabelaHistorico");
const contador = document.getElementById("contador");
const selectUnidade = document.getElementById("filtroUnidade");

const EVENTOS = {
    ENTRADA: { texto: "Entrada", classe: "badge-entrada" },
    SAIDA:   { texto: "Saída",   classe: "badge-saida" }
};

let resultado = []; // o que está na tela (é isso que vai pro CSV)

// ---------- Felipe | JS | filtros ----------
function aplicarFiltros() {
    const inicio = document.getElementById("dataInicio").value;   // "2026-11-01"
    const fim = document.getElementById("dataFim").value;
    const unidade = selectUnidade.value;
    const evento = document.getElementById("filtroEvento").value;

    if (inicio && fim && fim < inicio) {
        mostrarToast("Data fim não pode ser antes da data início", "erro");
        return;
    }

    resultado = eventos
        .filter(ev => {
            const dia = ev.dataHora.slice(0, 10);
            if (inicio && dia < inicio) return false;
            if (fim && dia > fim) return false;
            if (unidade && ev.unidade !== unidade) return false;
            if (evento && ev.tipo !== evento) return false;
            return true;
        })
        .sort((a, b) => b.dataHora.localeCompare(a.dataHora));

    renderizarTabela();
}

// ---------- Felipe | JS | tabela + contador ----------
function badgeEvento(tipo) {
    const ev = EVENTOS[tipo] || { texto: tipo, classe: "" };
    return `<span class="badge ${ev.classe}">${esc(ev.texto)}</span>`;
}

function renderizarTabela() {
    contador.textContent = resultado.length;

    if (resultado.length === 0) {
        tabela.innerHTML = `<tr><td colspan="5" class="vazio">Nenhum evento para esses filtros</td></tr>`;
        return;
    }

    tabela.innerHTML = resultado.map(ev => `
        <tr>
            <td>${formatarDataHora(ev.dataHora)}</td>
            <td>${esc(ev.visitante)}</td>
            <td>${esc(ev.unidade)}</td>
            <td>${badgeEvento(ev.tipo)}</td>
            <td>${esc(ev.operador)}</td>
        </tr>
    `).join("");
}

document.getElementById("formFiltros").addEventListener("submit", (e) => {
    e.preventDefault();
    aplicarFiltros();
});

// ---------- Felipe | JS | exportar CSV (gerado no próprio JS) ----------
function campoCsv(valor) {
    const texto = String(valor ?? "");
    return /[;"\n]/.test(texto) ? `"${texto.replace(/"/g, '""')}"` : texto;
}

document.getElementById("btnExportar").addEventListener("click", () => {
    if (resultado.length === 0) {
        mostrarToast("Nenhum evento para exportar", "erro");
        return;
    }

    const cabecalho = ["Data/Hora", "Visitante", "Unidade", "Evento", "Operador"];
    const linhas = resultado.map(ev => [
        formatarDataHora(ev.dataHora),
        ev.visitante,
        ev.unidade,
        (EVENTOS[ev.tipo] || { texto: ev.tipo }).texto,
        ev.operador
    ]);

    // ";" porque o Excel em português usa ponto e vírgula; o BOM faz os acentos abrirem certo
    const csv = "﻿" + [cabecalho, ...linhas]
        .map(linha => linha.map(campoCsv).join(";"))
        .join("\r\n");

    const blob = new Blob([csv], { type: "text/csv;charset=utf-8" });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = `historico-acessos-${hojeISO()}.csv`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(link.href);

    mostrarToast(`${resultado.length} eventos exportados`);
});

// ---------- Felipe | JS | carregar do backend ----------
async function carregar() {
    try {
        const [acessos, unidades] = await Promise.all([api("/api/acessos"), api("/api/unidades")]);
        eventos = paraEventos(acessos);
        selectUnidade.innerHTML = `<option value="">Todas</option>` +
            unidades.map(u => `<option value="${esc(u.numero)}">${esc(u.numero)}</option>`).join("");
        aplicarFiltros();
    } catch (erro) {
        tabela.innerHTML = `<tr><td colspan="5" class="vazio">${esc(erro.message)}</td></tr>`;
    }
}

carregar();
