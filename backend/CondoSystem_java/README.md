# CondoSystem — Reservas de áreas comuns

Spring Boot 3 (Java 17) + MySQL 8. As classes originais (`Morador`, `MoradorInadimplente`, `AreaComum`, `Reserva`, `Unidade`, `StatusReserva`, `Principal`) foram mantidas sem alteração em `src/main/java/condominio`; a API reaplica as mesmas regras sobre o banco.

## Como rodar
1. `mysql -u root -p < database/condosystem.sql`
2. Ajuste usuário/senha em `src/main/resources/application.properties` (ou variáveis `DB_USER` / `DB_PASSWORD`).
3. **Apague o `module-info.java` do projeto** (o Spring Boot não funciona com módulos JPMS vazios).
4. `mvn spring-boot:run` → http://localhost:8080
5. Front-end da pasta `frontend/` do repositório: **http://localhost:8080/app/index.html** (servido pelo próprio Spring, lendo `../../frontend`; troque com `condosystem.frontend-dir` se rodar de outra pasta). Também funciona pelo Live Server do VS Code (CORS liberado para `localhost` e `127.0.0.1`).

Usuários de exemplo (senha `Senha@123`): `sindico@condo.com`, `porteiro@condo.com`, `joao@condo.com`, `maria@condo.com` (inadimplente, R$ 150).

## Perfis e permissões
| Operação | Morador | Porteiro | Síndico |
|---|:-:|:-:|:-:|
| Auto-cadastro (nasce inativo, síndico aprova) | ✔ (público) | – | – |
| Cadastrar/aprovar/bloquear usuários, lançar/quitar taxa | – | – | ✔ |
| Criar/editar áreas comuns e unidades | – | – | ✔ |
| Consultar áreas e horários ocupados | ✔ | ✔ | ✔ |
| Solicitar reserva / ver as próprias / cancelar a própria | ✔ | – | – |
| Ver todas as reservas | – | ✔ | ✔ |
| Confirmar reserva / cancelar qualquer uma | – | – | ✔ |
| Registrar entrada e saída de visitantes | – | ✔ | – |
| Consultar visitantes | – | ✔ | ✔ |

## Endpoints (HTTP Basic: e-mail + senha)
| Método | Rota | Perfil |
|---|---|---|
| POST | `/api/cadastro/morador` | público |
| GET | `/api/unidades/publicas` | público |
| GET | `/api/auth/me` | logado |
| GET/POST | `/api/usuarios` (`?perfil=`, `?inadimplentes=true`) | síndico (GET também porteiro) |
| PUT | `/api/usuarios/{id}` (nome, cpf, email, unidadeId) | síndico |
| PATCH | `/api/usuarios/{id}/ativo` | síndico |
| POST | `/api/usuarios/{id}/taxa` · `/quitar` | síndico |
| GET/POST | `/api/unidades` | logado / síndico |
| GET/POST | `/api/areas` · PUT `/api/areas/{id}` · PATCH `/api/areas/{id}/ativa` | logado / síndico |
| POST | `/api/reservas` | morador |
| GET | `/api/reservas/minhas` | morador |
| GET | `/api/reservas?data=2026-10-20&status=SOLICITADA` | síndico, porteiro |
| GET | `/api/reservas/area/{areaId}?data=` | logado |
| PATCH | `/api/reservas/{id}/confirmar` | síndico |
| PATCH | `/api/reservas/{id}/cancelar` | morador (dono) / síndico |
| POST | `/api/acessos` · PATCH `/api/acessos/{id}/saida` | porteiro |
| GET | `/api/acessos?somenteAbertos=true` | porteiro, síndico |

Códigos: 400 dados inválidos · 401 não autenticado/inativo · 403 sem permissão · 404 não encontrado · 409 regra de negócio (horário ocupado, inadimplente, status inválido).

## Exemplo
```bash
curl -u joao@condo.com:Senha@123 -X POST localhost:8080/api/reservas \
  -H 'Content-Type: application/json' \
  -d '{"areaId":1,"inicio":"2026-12-10T18:00","fim":"2026-12-10T22:00","numeroConvidados":30}'
curl -u sindico@condo.com:Senha@123 -X PATCH localhost:8080/api/reservas/1/confirmar
```
