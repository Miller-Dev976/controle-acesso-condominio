/*
 * CondoSystem | JS | Conexão com o backend (Spring Boot)
 * Carregar ANTES do script de cada página.
 *
 * Login: o backend usa HTTP Basic (e-mail + senha). Depois do login guardamos
 * as credenciais no sessionStorage (somem ao fechar a aba) e mandamos em toda chamada.
 *
 * Endereço da API:
 *   - aberto por http://localhost:8080/app/...  -> mesma origem (recomendado)
 *   - aberto pelo Live Server (porta 5500 etc.) -> http://localhost:8080 (CORS liberado no backend)
 */
const API_BASE = location.port === "8080" ? "" : "http://localhost:8080";

// ================= sessão =================
const Sessao = {
    salvar(email, senha, usuario) {
        sessionStorage.setItem("auth", btoa(unescape(encodeURIComponent(`${email}:${senha}`))));
        sessionStorage.setItem("usuario", JSON.stringify(usuario));
    },
    auth() {
        return sessionStorage.getItem("auth");
    },
    usuario() {
        try { return JSON.parse(sessionStorage.getItem("usuario")); } catch { return null; }
    },
    perfil() {
        return Sessao.usuario()?.perfil;
    },
    sair() {
        sessionStorage.removeItem("auth");
        sessionStorage.removeItem("usuario");
    }
};

// ================= chamadas HTTP =================
/** Faz a chamada e devolve o JSON. Em erro lança Error com a mensagem do backend ({ erro: "..." }). */
async function api(caminho, { metodo = "GET", corpo, auth = Sessao.auth() } = {}) {
    const headers = {};
    if (auth) headers["Authorization"] = `Basic ${auth}`;
    if (corpo !== undefined) headers["Content-Type"] = "application/json";

    let resp;
    try {
        resp = await fetch(API_BASE + caminho, {
            method: metodo,
            headers,
            body: corpo !== undefined ? JSON.stringify(corpo) : undefined
        });
    } catch {
        throw new Error("Não foi possível falar com o servidor. O backend está rodando em localhost:8080?");
    }

    if (resp.status === 401 && auth === Sessao.auth() && Sessao.auth()) {
        // credenciais salvas deixaram de valer (usuário inativado, senha trocada...)
        Sessao.sair();
        irParaLogin();
        throw new Error("Sessão expirada. Faça login novamente.");
    }
    if (!resp.ok) {
        let msg = `Erro ${resp.status}`;
        try {
            const dados = await resp.json();
            msg = dados.erro || dados.message || msg;
        } catch { /* corpo vazio ou não-JSON */ }
        if (resp.status === 401) msg = "E-mail ou senha inválidos, ou usuário ainda não aprovado.";
        if (resp.status === 403) msg = "Seu perfil não tem permissão para esta operação.";
        throw new Error(msg);
    }
    if (resp.status === 204) return null;
    const texto = await resp.text();
    return texto ? JSON.parse(texto) : null;
}

// ================= navegação / menu =================
// caminho relativo até a raiz do frontend (index.html): páginas ficam em pages/
const RAIZ = location.pathname.includes("/pages/") ? "../" : "";

function irParaLogin() {
    location.href = RAIZ + "index.html";
}

/** Página inicial de cada perfil depois do login. */
function paginaInicial(perfil) {
    switch (perfil) {
        case "PORTEIRO": return "pages/portaria.html";
        case "MORADOR":  return "pages/reservas.html";
        default:         return "pages/dashboard.html"; // SINDICO
    }
}

/** Quais itens do menu cada perfil enxerga (nome do arquivo da página). */
const MENU_POR_PERFIL = {
    SINDICO:  ["dashboard.html", "moradores.html", "visitantes.html", "historico.html", "reservas.html", "portaria.html"],
    PORTEIRO: ["portaria.html", "visitantes.html", "historico.html", "moradores.html", "reservas.html"],
    MORADOR:  ["reservas.html"]
};

/**
 * Chamar no topo de toda página interna.
 * Sem login -> volta para o index.html. Perfil sem acesso -> vai para a página inicial dele.
 * Também esconde do menu o que o perfil não usa e liga o botão "Sair".
 */
function protegerPagina(perfisPermitidos) {
    const usuario = Sessao.usuario();
    if (!Sessao.auth() || !usuario) {
        irParaLogin();
        throw new Error("não logado"); // interrompe o restante do script da página
    }
    if (perfisPermitidos && !perfisPermitidos.includes(usuario.perfil)) {
        location.href = RAIZ + paginaInicial(usuario.perfil);
        throw new Error("sem permissão");
    }

    const permitidas = MENU_POR_PERFIL[usuario.perfil] || [];
    document.querySelectorAll(".menu a").forEach(a => {
        const arquivo = a.getAttribute("href").split("/").pop();
        if (!permitidas.includes(arquivo)) a.remove();
    });

    const sair = document.querySelector(".botao-sair");
    if (sair) {
        sair.title = `${usuario.nome} (${usuario.perfil.toLowerCase()})`;
        sair.addEventListener("click", () => {
            Sessao.sair();
            irParaLogin();
        });
    }
    return usuario;
}

// ================= utilitários de tela (usados por todas as páginas) =================
// evita que texto vire HTML na tabela
function esc(texto) {
    return String(texto ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
}

// "2026-11-10T18:00:00" -> "10/11/2026 18:00"  |  "2026-11-10" -> "10/11/2026"
function formatarDataHora(iso) {
    if (!iso) return "-";
    const [data, hora] = String(iso).split("T");
    const [ano, mes, dia] = data.split("-");
    return `${dia}/${mes}/${ano}${hora ? " " + hora.slice(0, 5) : ""}`;
}

// data de hoje no formato "2026-11-26" (fuso local)
function hojeISO() {
    const d = new Date();
    const pad = n => String(n).padStart(2, "0");
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

function formatarMoeda(valor) {
    return Number(valor || 0).toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
}

// toast: tipo = "sucesso" | "erro"
function mostrarToast(mensagem, tipo = "sucesso") {
    let area = document.querySelector(".toast-area");
    if (!area) {
        area = document.createElement("div");
        area.className = "toast-area";
        document.body.appendChild(area);
    }
    const toast = document.createElement("div");
    toast.className = `toast toast-${tipo}`;
    toast.textContent = mensagem;
    area.appendChild(toast);
    setTimeout(() => toast.classList.add("saindo"), 3200);
    setTimeout(() => toast.remove(), 3600);
}
