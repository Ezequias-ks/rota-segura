# Rota Segura — Backend API & Painel Administrativo (Laravel 13.x)

Backend oficial do ecossistema **Rota Segura** (**Kias Tech**), desenvolvido em **Laravel 13.x** sobre **PHP 8.4** e **MySQL** compatível com **Hostinger Premium Web Hosting**.

## Endpoints da API REST (`/api/v1`)

- `GET /api/v1/saude` — Health check do serviço.
- `POST /api/v1/auth/cadastro` — Cria conta de motorista (`GRATUITO` ou trial `PRO_ATIVO`), cria configuração inicial do veículo e retorna token Sanctum Bearer.
- `POST /api/v1/auth/login` — Autentica com e-mail e senha e retorna token Bearer.
- `GET /api/v1/auth/eu` — Retorna perfil e status do plano (`auth:sanctum`).
- `PUT /api/v1/auth/perfil` — Atualiza nome, Cidade/UF ou senha (`auth:sanctum`).
- `POST /api/v1/auth/logout` — Revoga o token atual (`auth:sanctum`).
- `POST /api/v1/auth/logout-todos` — Encerra todas as sessões (`auth:sanctum`).
- `DELETE /api/v1/auth/conta` — Exclusão definitiva da conta e dados sincronizados (LGPD).
- `GET /api/v1/sincronizacao` — Baixa configuração do veículo, zonas de risco do usuário e relatos comunitários verificados.
- `POST /api/v1/sincronizacao` — Sincronização bidirecional (Last-Write-Wins por `atualizado_em_ms` e `uuid_zona_local`).
- `GET /api/v1/comunidade/relatos` — Lista alertas comunitários verificados (filtro opcional `cidade_uf`).
- `POST /api/v1/comunidade/relatos` — Envia novo relato comunitário (agrupa duplicados por cidade + texto normalizado).

## Painel Administrativo (`/admin`)

- `GET /admin/entrar` — Login por sessão (exclusivo `papel = ADMIN`).
- `GET /admin` — Métricas gerais e relatos pendentes.
- `GET /admin/usuarios` — Gestão de motoristas e atualização de planos (`GRATUITO`, `PRO_ATIVO`, `EXPIRADO`).
- `GET /admin/relatos` — Moderação dos relatos da comunidade (`PENDENTE`, `VERIFICADO`, `REJEITADO`).

## Agendamento (Cron Job Hostinger)

```bash
* * * * * cd /home/SEU_USUARIO/domains/SEU_DOMINIO/backend && php artisan schedule:run >> /dev/null 2>&1
```

O comando `php artisan rotasegura:expirar-planos` roda diariamente às `03:00` e marca assinaturas vencidas como `EXPIRADO`.
