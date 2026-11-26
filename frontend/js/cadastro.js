/*
 * Felipe | JS | Página moradores - cadastro de moradores (frontend/pages/moradores.html)
 * Carregar depois do js/api.js.
 *
 * Dados vêm do backend:
 *   GET   /api/usuarios?perfil=MORADOR   -> [{ id, nome, cpf, email, perfil, ativo, unidadeId, unidade, taxaPendente }]
 *   GET   /api/unidades                  -> [{ id, numero }]
 *   POST  /api/usuarios                  (síndico) cadastra { nome, cpf, email, senha, perfil: "MORADOR", unidadeId }
 *   PUT   /api/usuarios/{id}             (síndico) edita   { nome, cpf, email, unidadeId }
 *   PATCH /api/usuarios/{id}/ativo       (síndico) { ativo: true|false }
 *   POST  /api/usuarios/{id}/taxa|quitar (síndico) { valor }
 * O porteiro só consulta a lista.
 */

// ================= Felipe | JS | Login e perfil =================
const usuarioLogado = protegerPagina(["SINDICO", "PORTEIRO"]);
const ehSindico = usuarioLogado.perfil === "SINDICO";

// ================= Felipe | JS | Dados =================
let moradores = [];
let unidades = [];

function buscarMorador(id) {
    return moradores.find(m => m.id === Number(id));
}

// ================= Felipe | JS | Página: moradores =================
const cardForm = document.getElementById("cardForm");
const form = document.getElementById("formMorador");
const tituloForm = document.getElementById("tituloForm");
const btnSalvar = document.getElementById("btnSalvar");
const tabela = document.getElementById("tabelaMoradores");
const campoCpf = document.getElementById("cpf");
const campoSenha = document.getElementById("senha");
const grupoSenha = document.getElementById("grupoSenha");
const selectUnidade = document.getElementById("unidade");
const btnAbrirForm = document.getElementById("btnAbrirForm");

let idEmEdicao = null; // null = cadastrando, número = editando

if (!ehSindico) btnAbrirForm.remove(); // porteiro só consulta

// ---------- Felipe | JS | select de unidades ----------
function renderizarUnidades() {
    selectUnidade.innerHTML = `<option value="">Selecione a unidade</option>` +
        unidades.map(u => `<option value="${u.id}">${esc(u.numero)}</option>`).join("");
}

// ---------- Felipe | JS | abrir / fechar formulário ----------
function abrirForm(morador) {
    idEmEdicao = morador ? morador.id : null;
    tituloForm.textContent = morador ? "Editar morador" : "Novo morador";
    btnSalvar.textContent = morador ? "Salvar alterações" : "Cadastrar";
    form.reset();
    // senha só no cadastro (a edição não troca senha)
    grupoSenha.classList.toggle("oculto", Boolean(morador));
    campoSenha.required = !morador;
    if (morador) {
        document.getElementById("nome").value = morador.nome;
        campoCpf.value = morador.cpf;
        document.getElementById("email").value = morador.email;
        selectUnidade.value = morador.unidadeId ?? "";
    }
    cardForm.classList.remove("oculto");
    document.getElementById("nome").focus();
}
function fecharForm() {
    cardForm.classList.add("oculto");
    form.reset();
    idEmEdicao = null;
}

btnAbrirForm.addEventListener("click", () => {
    if (cardForm.classList.contains("oculto") || idEmEdicao !== null) abrirForm(null);
    else fecharForm();
});
document.getElementById("btnCancelar").addEventListener("click", fecharForm);

// ---------- Felipe | JS | máscara de CPF ----------
function somenteDigitos(texto) {
    return texto.replace(/\D/g, "");
}

campoCpf.addEventListener("input", () => {
    const d = somenteDigitos(campoCpf.value).slice(0, 11);
    campoCpf.value = d
        .replace(/(\d{3})(\d)/, "$1.$2")
        .replace(/(\d{3})(\d)/, "$1.$2")
        .replace(/(\d{3})(\d{1,2})$/, "$1-$2");
});

// ---------- Felipe | JS | tabela ----------
function badgeSituacao(m) {
    return m.taxaPendente > 0
        ? `<span class="badge badge-inadimplente">Inadimplente</span>`
        : `<span class="badge badge-ok">Financeira OK</span>`;
}

function badgeStatus(m) {
    return m.ativo
        ? `<span class="badge badge-ativo">Ativo</span>`
        : `<span class="badge badge-inativo">Inativo</span>`;
}

function botoesAcao(m) {
    if (!ehSindico) return "-";
    return `
        <div class="acoes">
            <button class="btn btn-secundario btn-pequeno" data-acao="editar" data-id="${m.id}">Editar</button>
            ${m.ativo
                ? `<button class="btn btn-perigo btn-pequeno" data-acao="inativar" data-id="${m.id}">Inativar</button>`
                : `<button class="btn btn-secundario btn-pequeno" data-acao="reativar" data-id="${m.id}">Ativar</button>`}
            <button class="btn btn-secundario btn-pequeno" data-acao="taxa" data-id="${m.id}">Lançar taxa</button>
            ${m.taxaPendente > 0
                ? `<button class="btn btn-secundario btn-pequeno" data-acao="quitar" data-id="${m.id}">Quitar</button>`
                : ""}
        </div>`;
}

function renderizarTabela() {
    if (moradores.length === 0) {
        tabela.innerHTML = `<tr><td colspan="7" class="vazio">Nenhum morador cadastrado</td></tr>`;
        return;
    }
    tabela.innerHTML = moradores.map(m => `
        <tr class="${m.ativo ? "" : "linha-inativa"}">
            <td>${esc(m.nome)}</td>
            <td>${esc(m.cpf)}</td>
            <td>${m.unidade ? esc(m.unidade) : "-"}</td>
            <td>${badgeSituacao(m)}</td>
            <td>${formatarMoeda(m.taxaPendente)}</td>
            <td>${badgeStatus(m)}</td>
            <td>${botoesAcao(m)}</td>
        </tr>
    `).join("");
}

async function carregar() {
    try {
        [moradores, unidades] = await Promise.all([
            api("/api/usuarios?perfil=MORADOR"),
            api("/api/unidades")
        ]);
        renderizarUnidades();
        renderizarTabela();
    } catch (erro) {
        tabela.innerHTML = `<tr><td colspan="7" class="vazio">${esc(erro.message)}</td></tr>`;
    }
}

// lê um valor em reais digitado pelo usuário ("150", "150,50")
function pedirValor(mensagem) {
    const texto = prompt(mensagem);
    if (texto === null) return null;
    const valor = Number(texto.replace(/\./g, "").replace(",", "."));
    if (!(valor > 0)) {
        mostrarToast("Informe um valor maior que zero", "erro");
        return null;
    }
    return valor;
}

tabela.addEventListener("click", async (e) => {
    const botao = e.target.closest("button[data-acao]");
    if (!botao) return;
    const morador = buscarMorador(botao.dataset.id);
    const acao = botao.dataset.acao;

    if (acao === "editar") {
        abrirForm(morador);
        return;
    }

    try {
        botao.disabled = true;
        if (acao === "inativar" || acao === "reativar") {
            const ativo = acao === "reativar";
            await api(`/api/usuarios/${morador.id}/ativo`, { metodo: "PATCH", corpo: { ativo } });
            mostrarToast(`${morador.nome} foi ${ativo ? "ativado" : "inativado"}`);
        } else if (acao === "taxa") {
            const valor = pedirValor(`Valor da taxa para ${morador.nome} (R$):`);
            if (valor === null) return;
            await api(`/api/usuarios/${morador.id}/taxa`, { metodo: "POST", corpo: { valor } });
            mostrarToast(`Taxa de ${formatarMoeda(valor)} lançada para ${morador.nome}`);
        } else if (acao === "quitar") {
            const valor = pedirValor(`Valor pago por ${morador.nome} (pendente: ${formatarMoeda(morador.taxaPendente)}):`);
            if (valor === null) return;
            await api(`/api/usuarios/${morador.id}/quitar`, { metodo: "POST", corpo: { valor } });
            mostrarToast(`Pagamento de ${formatarMoeda(valor)} registrado`);
        }
        await carregar();
    } catch (erro) {
        mostrarToast(erro.message, "erro");
    } finally {
        botao.disabled = false;
    }
});

// ---------- Felipe | JS | cadastrar / editar ----------
form.addEventListener("submit", async (e) => {
    e.preventDefault();

    const dados = {
        nome: document.getElementById("nome").value.trim(),
        cpf: campoCpf.value.trim(),
        email: document.getElementById("email").value.trim(),
        unidadeId: Number(selectUnidade.value) || null
    };

    if (somenteDigitos(dados.cpf).length !== 11) {
        mostrarToast("CPF precisa ter 11 dígitos", "erro");
        campoCpf.focus();
        return;
    }

    // Regra: CPF duplicado não entra (o banco também barra; aqui é só para avisar antes)
    const duplicado = moradores.some(m =>
        somenteDigitos(m.cpf) === somenteDigitos(dados.cpf) && m.id !== idEmEdicao
    );
    if (duplicado) {
        mostrarToast("Já existe um morador com esse CPF", "erro");
        campoCpf.focus();
        return;
    }

    btnSalvar.disabled = true;
    try {
        if (idEmEdicao === null) {
            await api("/api/usuarios", {
                metodo: "POST",
                corpo: { ...dados, senha: campoSenha.value, perfil: "MORADOR" }
            });
            mostrarToast(`${dados.nome} cadastrado com sucesso`);
        } else {
            await api(`/api/usuarios/${idEmEdicao}`, { metodo: "PUT", corpo: dados });
            mostrarToast("Morador atualizado");
        }
        fecharForm();
        await carregar();
    } catch (erro) {
        mostrarToast(erro.message, "erro");
    } finally {
        btnSalvar.disabled = false;
    }
});

carregar();
