# CondoAccess — Controle de Acesso e Análise de Dados para Condomínios

**Disciplina:** Projeto de Extensão em Desenvolvimento de Sistemas
**Repositório GitHub:** https://github.com/Miller-Dev976/controle-acesso-condominio

## Equipe

| Nome do Aluno | Matrícula / RA | Papel Principal |
|---|---|---|
| Miller Alan ([@Miller-Dev976](https://github.com/Miller-Dev976)) | 3024101372 | Scrum Master · Front-end e Banco de Dados |
| Kamilly Carvalho Neri ([@DesenvoloperGirl](https://github.com/DesenvoloperGirl)) | [3024100709] | Back-end (Java / Spring Boot), API e Banco de Dados |
| Felipe ([@Lipe1429](https://github.com/Lipe1429)) | [3024100844] | Front-end / UI-UX |

---

## 1. Visão Geral do Projeto

O CondoAccess é um sistema web que substitui o caderno de portaria e as planilhas
soltas por um registro digital, rastreável e consultável de tudo o que acontece na
portaria e nas áreas comuns de um condomínio. Feito para síndicos, porteiros e
moradores, ele controla entrada e saída de visitantes, gerencia reservas de áreas
comuns com regras de negócio garantidas no banco de dados, e organiza cadastros com
aprovação de moradores pelo síndico. Seu principal valor é unir segurança operacional
e gestão baseada em dados (indicadores e exportação CSV) em um sistema simples, de
baixo custo e com perfis de acesso bem definidos.

## 2. O Problema e a Motivação

Condomínios de pequeno e médio porte ainda controlam acesso com cadernos de papel,
planilhas improvisadas ou mensagens de WhatsApp: registros se perdem, não há como
auditar quem entrou, quando e a serviço de quem, e o síndico não consegue responder
perguntas simples como "quantos visitantes estão dentro agora?" ou "quais moradores
estão inadimplentes?". Reservas de áreas comuns geram conflitos de horário e
discussões por falta de uma regra clara e centralizada. O projeto nasce para
digitalizar esses fluxos com software leve, acessível e capaz de transformar o
registro operacional em informação útil para a comunidade condominial.

## 3. Objetivos

- **Objetivo Geral:** Desenvolver um sistema web de controle de acesso e gestão
  condominial que registre entradas/saídas, organize reservas e cadastros, e
  forneça indicadores e exportação de dados para análise.

- **Objetivos Específicos:**
  - Implementar autenticação por e-mail/senha com três perfis (SÍNDICO, PORTEIRO, MORADOR);
  - Permitir auto-cadastro de morador com aprovação pelo síndico;
  - Gerenciar unidades, áreas comuns, usuários e taxas (lançar/quitar);
  - Controlar reservas de áreas comuns com regras de conflito e inadimplência;
  - Registrar entrada e saída de visitantes na portaria;
  - Disponibilizar histórico consultável com filtros e exportação CSV;
  - Exibir painel operacional com indicadores do condomínio;
  - Aplicar boas práticas de versionamento (branches, Pull Requests, commits).

## 4. Análise de Concorrentes / Soluções Existentes

| Solução/Concorrente | Pontos Fortes | Pontos Fracos | Nosso Diferencial |
|---|---|---|---|
| TownSq / Superlógica (suites de gestão) | Completos, consolidados no mercado | Caros, complexos, foco administrativo | Acesso + reservas + inadimplência integrados, simples e de baixo custo |
| Serviços de portaria remota (ex.: Kiper) | Operação 24h, integração com hardware | Mensalidade alta, dependência de central terceirizada | Gestão autônoma e local, com regras garantidas no banco |
| Caderno de papel / WhatsApp / planilhas | Custo zero, hábito consolidado | Sem rastreabilidade, sem busca, conflitos de reserva, registros se perdem | Digitalização com histórico auditável, aprovação de cadastro e exportação CSV |

## 5. Escopo e Limitações

### 5.1. O que o sistema FAZ (No Escopo)
- Login por e-mail/senha (HTTP Basic) e menu conforme o perfil;
- Auto-cadastro de morador (inativo até aprovação do síndico);
- Gestão de usuários: aprovar/bloquear, editar, lançar/quitar taxa;
- CRUD de unidades e áreas comuns;
- Reservas: solicitar (morador), listar minhas/todas, confirmar (síndico), cancelar (dono/síndico);
- Regras de reserva garantidas no banco (trigger): conflito de horário e morador inadimplente;
- Portaria: registrar entrada e saída de visitantes, listar somente abertos;
- Histórico de acessos com filtros (período, unidade, evento) e exportação CSV;
- Dashboard do síndico: moradores ativos, aguardando aprovação, inadimplentes, reservas a confirmar, visitantes dentro agora;
- Front-end servido pelo próprio Spring (`/app/index.html`) + CORS para Live Server.

### 5.2. O que o sistema NÃO FAZ (Fora do Escopo/Limitações)
- Não haverá aplicativo mobile nativo nesta versão;
- Não haverá integração com hardware físico (catracas, biometria, câmeras);
- Não haverá suporte a múltiplos condomínios (instância única);
- Não haverá envio real de notificações (WhatsApp/e-mail) nem pagamentos;
- Não haverá gráficos temporais (horário de pico, tendências) nesta versão — ver seção 9.

## 6. Arquitetura e Tecnologias (Tech Stack)

- **Front-end:** HTML5, CSS3, JavaScript (ES6+), Fetch API, fonte Jost (Google Fonts); sessão em `sessionStorage`; CSV gerado no cliente.
- **Back-end:** Java 17, Spring Boot 3.3.5 (Web, Security, JDBC, Validation), Maven; autenticação HTTP Basic + BCrypt; regras de reserva também em trigger no banco.
- **Banco de Dados:** MySQL 8 (XAMPP); script `backend/condosystem.sql` (tabelas, trigger, views e seed).
- **Ferramentas e DevOps:** Git/GitHub (branches, Pull Requests), Eclipse / VS Code (Live Server), XAMPP, Maven, draw.io (diagramas).

Arquitetura em camadas: Front-end (páginas + `js/api.js`) → API REST (controllers → services) → MySQL (JDBC + trigger).

```text
controle-acesso-condominio/
├── backend/
│   ├── condosystem.sql
│   └── CondoSystem_java/
│       ├── pom.xml
│       └── src/main/
│           ├── java/condominio/   (api, config, controller, service + domínio)
│           └── resources/         (application.properties, application.yml, static)
├── frontend/
│   ├── index.html                 (login)
│   ├── js/                        (api.js, cadastro.js, historico.js)
│   └── pages/                     (dashboard, portaria, moradores, visitantes, historico, reservas + css)
├── diagrama/                      (drawio + png)
└── Passo a Passo/                 (guia de acesso em PDF)
```

## 7. Modelagem do Sistema (UML)

**Diagrama de Classes:** [`diagrama/diagrama-classes-condo-system.drawio.png`](diagrama/diagrama-classes-condo-system.drawio.png)
(fonte editável: `diagrama/diagrama-classes-condo-system.drawio` e `diagrama/diagrama-condo-system.drawio`).

**Casos de Uso:**

| UC | Caso de Uso | Ator |
|---|---|---|
| UC01 | Autenticar-se | Todos |
| UC02 | Auto-cadastrar morador | Público |
| UC03 | Aprovar/bloquear usuário | Síndico |
| UC04 | Gerenciar unidades e áreas comuns | Síndico |
| UC05 | Lançar/quitar taxa | Síndico |
| UC06 | Solicitar reserva | Morador |
| UC07 | Confirmar/cancelar reserva | Síndico / Morador (dono) |
| UC08 | Registrar entrada/saída de visitante | Porteiro |
| UC09 | Consultar histórico e exportar CSV | Porteiro, Síndico |
| UC10 | Visualizar dashboard operacional | Síndico |

**MER (resumo do schema real):**

```mermaid
erDiagram
    UNIDADE ||--o{ MORADOR : abriga
    USUARIO ||--o| MORADOR : "perfil morador"
    MORADOR ||--o{ RESERVA : solicita
    AREA_COMUM ||--o{ RESERVA : recebe
    UNIDADE ||--o{ REGISTRO_ACESSO : "recebe visita"
    RESERVA ||--o{ REGISTRO_ACESSO : "origina convidado"
    USUARIO ||--o{ REGISTRO_ACESSO : "porteiro registra"

    USUARIO {
        bigint id PK
        string nome
        string cpf UK
        string email UK
        string senha_hash
        enum perfil
        bool ativo
    }
    MORADOR {
        bigint usuario_id PK,FK
        bigint unidade_id FK
        decimal taxa_pendente
    }
    UNIDADE {
        bigint id PK
        string numero UK
    }
    AREA_COMUM {
        bigint id PK
        string nome UK
        int capacidade
        bool ativa
    }
    RESERVA {
        bigint id PK
        bigint morador_id FK
        bigint area_comum_id FK
        datetime inicio
        datetime fim
        enum status
    }
    REGISTRO_ACESSO {
        bigint id PK
        string nome_visitante
        bigint unidade_id FK
        bigint reserva_id FK
        bigint porteiro_id FK
        datetime entrada
        datetime saida
    }
```

## 8. Dificuldades e Desafios Encontrados

- **Duas versões do back-end** (exercício de console vs. aplicação web) geraram
  desalinhamento com o front; resolvido migrando o domínio para Spring Boot + JDBC
  e documentando o guia de acesso (`Passo a Passo/`).
- **`module-info.java` (JPMS) incompatível** com Spring Boot; removido para permitir o boot.
- **Garantir regras de reserva sob concorrência**; resolvido com trigger
  `BEFORE INSERT` no MySQL (inadimplente + conflito de horário).
- **Integrar front separado com autenticação Basic e CORS**; resolvido com
  `js/api.js` centralizado e o Spring servindo o front em `/app/`.
- **CSV compatível com Excel pt-BR**; resolvido com BOM + separador `;`.
- **Padronização de commits e fluxo de PRs** da equipe; em andamento (Fe já usa branch+PR).

## 9. Próximos Passos (Melhorias Futuras)

- Painel analítico com gráficos (Chart.js): acessos por dia/hora, top unidades/visitantes, tempo médio de permanência; endpoints `/api/dashboard/*`.
- Evento de acesso NEGADO e carga de dados (seed) de acessos para demonstração.
- Testes automatizados (JUnit) das regras de negócio.
- Substituir HTTP Basic por JWT e recuperação de senha.
- Pré-autorização de visitante por QR Code.
- Relatórios em PDF para assembleias.
- Tags/releases versionadas e CI (GitHub Actions).
- Versão PWA/mobile para o morador.

## 10. Instruções de Execução (Como Rodar o Projeto)

**Pré-requisitos:** JDK 17+, Maven 3.8+, MySQL 8 (XAMPP) e navegador moderno.

1. Clone o repositório:
   ```bash
   git clone https://github.com/Miller-Dev976/controle-acesso-condominio.git
   cd controle-acesso-condominio
   ```
2. Inicie o MySQL (XAMPP → Start no MySQL, porta 3306).
3. Crie o banco e a carga inicial:
   ```bash
   mysql -u root -p < backend/condosystem.sql
   ```
   (ou importe `backend/condosystem.sql` pelo phpMyAdmin)
4. Ajuste as credenciais do banco em `backend/CondoSystem_java/src/main/resources/application.properties`
   ou via variáveis `DB_USER` / `DB_PASSWORD` (padrão `root` / vazio = XAMPP).
5. Suba o back-end:
   ```bash
   cd backend/CondoSystem_java
   mvn spring-boot:run
   ```
   (ou no Eclipse: `CondoSystemApplication.java` → Run As → Java Application)
6. Abra no navegador: **http://localhost:8080/app/index.html**
   (alternativa: Live Server na pasta `frontend/` — CORS já liberado).
7. Usuários de demonstração (senha `Senha@123`):

   | Perfil | E-mail |
   |---|---|
   | Síndico | sindico@condo.com |
   | Porteiro | porteiro@condo.com |
   | Morador | joao@condo.com |
   | Morador (inadimplente) | maria@condo.com |

**Problemas comuns:** porta 8080 em uso (pare a execução anterior); erro de conexão
(confira MySQL ativo e usuário/senha); login recusado (usuário precisa estar `ativo=1`).
