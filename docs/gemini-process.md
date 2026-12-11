# Rota Segura — Registro de Processo, Progresso e Planejamento (Gemini)

Arquivo de acompanhamento contínuo entre o usuário (Ezequias / Kias Tech) e o agente de engenharia.
Toda proposta relevante, diff planejado, alteração executada e decisão técnica é registrada aqui para controle total do projeto.

---

## 1. Regra de Controle e Fluxo de Trabalho

- **Aprovação prévia:** Nenhuma alteração de código ou estrutura é executada sem apresentação prévia do plano/diff e aprovação explícita do usuário.
- **Nomenclatura obrigatória em `pt-BR`:** Todas as classes, objetos, funções, tabelas, entidades, enums e variáveis do projeto Rota Segura devem usar nomes em português do Brasil (sem acentos nos identificadores).
- **Padrão técnico base:** Dinheiro em centavos inteiros, distâncias em quilômetros (`km`), processamento de tela 100% local (LGPD / Offline-First), preservação da licença MIT do **GigFlow** (`Copyright (c) 2026 Emre Karaaslan`).

---

## 2. Ambiente Verificado na Workspace

- **Repositório Git:** branch `main` (`origin`: `https://github.com/Ezequias-ks/rota-segura.git`)
- **Ferramentas detectadas localmente (verificado em 10/12/2026):**
  - `PHP 8.4.20` *(compatível com Laravel 13.x; extensões ativas incluem `pdo_mysql`, `mysqli`, `curl`, `openssl`, `mbstring`, `zip`, `xml`, `sodium`, `pcntl`; sem `pdo_sqlite`)*
  - `Composer`: **não instalado** neste ambiente *(necessário instalar ou baixar `composer.phar` com acesso de rede para inicializar `backend/`)*
  - `MySQL` / `Docker`: cliente `/usr/bin/mysql` e `/usr/bin/docker` presentes, sem servidor MySQL rodando na porta `3306` no momento
  - `OpenJDK 22` e `Node.js v20.19.5` *(da verificação inicial)*
  - `Gradle` / `ANDROID_HOME` / `ANDROID_SDK_ROOT`: não configurados neste terminal *(compilação Android realizada via GitHub Actions)*.

---

## 3. Progresso Executado

### Etapa 0 — Mapeamento Inicial (Concluída)
- Inspeção de `README.md`, `docs/prompt-agent.md` e `docs/planejamento-rota-segura.md`.
- Constatado que o repositório continha apenas documentação (sem `android/`, `ios/`, `backend/` ou `LICENSE`).

### Etapa 1 — Fundação do Repositório e Importação do GigFlow (Concluída)
- Criado `LICENSE` na raiz preservando a licença MIT original (`Copyright (c) 2026 Emre Karaaslan`) + modificações Kias Tech.
- Criado `.gitignore` raiz cobrindo Android/Gradle, iOS/Xcode, Backend Laravel e arquivos sensíveis (`.env`, keystores).
- Clonada a base `https://github.com/w0wzahh/GigFlow.git` para `android/` e removido o `.git` interno para integrar ao monorepo.

### Etapa 2 — Organização de `android/` e Adequações Iniciais (Concluída)
- Movido o projeto Gradle de `android/android/` para a raiz `android/`, removendo arquivos duplicados do monorepo original (`docs/`, `scripts/`, `CONTRIBUTING.md`, `SECURITY.md`, `icon.png`, `.gitignore`, `README.md`, `LICENSE` redundante).
- Renomeado `rootProject.name` para `"RotaSegura"` em `android/settings.gradle.kts`.
- Restrito `android:packageNames` em `android/app/src/main/res/xml/accessibility_service_config.xml` para `com.ubercab.driver,com.taxis99,com.app99.driver`.
- Desativado o polling para `api.github.com/repos/w0wzahh/GigFlow/releases/latest` em `android/app/src/main/java/app/gigflow/driver/UpdateChecker.kt`.

### Etapa 3 — MVP Android Offline-First, Multi-idioma e Build APK via CI (Concluída / Em Testes)
- Implementado núcleo em `pt-BR` (`NormalizadorTexto.kt`, `ModelosRota.kt`, `BancoLocal.kt`, `AnalisadorOferta.kt`, `MotorRegras.kt`, `ControladorSobreposicao.kt`).
- Integrado cálculo de combustível, prioridade máxima de área de risco, alertas sonoro/vibratório e telas de configuração em `AssistScreen.kt` e `GigFlowAccessibilityService.kt`.
- Implementado suporte multi-idioma (`IdiomaApp.kt`, `pt-BR` padrão, `es-ES` e `en-US`) com seletor em **Assistente → Preferências → Idioma**.
- Configurado workflow `.github/workflows/android-apk.yml` usando `sdkmanager` nativo do runner + Gradle `9.1.0` + JDK 17.
- **Status atual:** APK (`app-debug.apk`) compilado com sucesso no GitHub Actions, baixado e em **testes práticos em dispositivo Android** pelo responsável.

### Pesquisa de Fontes Públicas de Risco e Planejamento da Etapa 4 (Concluída em 10/12/2026)
- **Levantamento de fontes públicas de áreas de risco em tempo real no Brasil:**
  - **Instituto Fogo Cruzado (`api.fogocruzado.org.br`, API v2 REST/JSON):** principal fonte em tempo real de disparos/tiroteios, presença policial e vítimas (com `latitude`, `longitude`, `address`, `neighborhood`, `city`, `state` e header `X-Last-Update`), cobrindo regiões metropolitanas do **RJ, Recife, Salvador e Belém**. Acesso gratuito, porém exige autorização prévia e alinhamento de termos para uso comercial.
  - **OTT (Onde Tem Tiroteio):** opera via app/redes sociais, **não possui API pública aberta**.
  - **SSP-SP / ISP-RJ (CKAN) / SINESP / Base dos Dados:** dados oficiais consolidados apenas em lotes **mensais** (úteis futuramente como camada estatística recorrente, não para tempo real).
  - **CEMADEN / Defesas Civis (ex.: RS GraphQL, Alerta Rio, CGE-SP):** cobertura fragmentada focada em alagamentos/desastres (possível complemento futuro).
- **Inspeção de alinhamento no núcleo Android:** revisados `ModelosRota.kt`, `BancoLocal.kt`, `MotorRegras.kt` e `NormalizadorTexto.kt` para garantir que a normalização e os campos do backend espelhem exatamente o SQLite local (`< 10 ms` offline-first).
- **Diretriz definida pelo responsável:** iniciar o backend Laravel considerando na Fase 1 apenas a **API do Fogo Cruzado** somada à **funcionalidade colaborativa do usuário alertar áreas de risco**.
- **Plano técnico da Etapa 4 elaborado e documentado** *(sem alterações de código no `backend/` até liberação do Composer/ambiente e confirmação dos parâmetros de negócio)*.

---

## 4. Achados Técnicos na Base GigFlow (`android/`)

1. **Persistência enxuta:** `LocalDb.kt` usa `SQLiteOpenHelper` puro (zero dependências Room/KSP/Compose), alinhado à diretriz de manter o app leve.
2. **Parser atual (`OfferParser.kt`):**
   - `MONEY` embutido não inclui `R$`/`BRL` diretamente (depende de `extraMoney`);
   - `KM` aceita apenas ponto decimal (`\d+(?:\.\d+)?`), não captura vírgula brasileira (`3,5 km`) nem metros (`450 m`);
   - Precisa distinguir distância até o embarque (`extraDistanceKm`) + distância da viagem para cálculo de custo total de combustível.
3. **Motor de regras (`RuleEngine.kt`):**
   - Calcula apenas `perMileCents` e `perHourCents` brutos; ainda não desconta combustível (`km/L` + `R$/L`) nem verifica `risk_zones` com prioridade máxima.
4. **Identidade e links legados:**
   - `applicationId` / `namespace` ainda estão como `app.gigflow.driver`;
   - `AssistScreen.kt` ainda contém links externos para o repositório e políticas do `w0wzahh/GigFlow` (devem ser substituídos pelos canais/políticas da Kias Tech, mantendo a tela de licenças MIT).

---

## 5. Planos Futuros (Roadmap de Execução)

### Etapa 3 — Núcleo Android do Rota Segura (`android/`) (Concluída — MVP Offline-First)
- Criado `NormalizadorTexto.kt` (normalização Unicode sem acentos e caixa baixa) e `ModelosRota.kt` (`ZonaRisco`, `ConfiguracaoCombustivelVeiculo`, `RegraAplicativo`, `OfertaBrasilDetectada`, `OfertaAvaliadaRota`, `VereditoRota`) no pacote `br.com.kiastech.rotasegura.nucleo`.
- Criado `BancoLocal.kt` (`SQLiteOpenHelper`, banco `rota_segura.db`) com as tabelas `zonas_risco`, `configuracao_combustivel_veiculo` e `regras_aplicativos` + seed inicial.
- Criado `AnalisadorOferta.kt` para padrões brasileiros (`R$`, vírgula decimal, `km` e `m`, soma de distância até embarque + trajeto, `min`, extração de candidatos de endereço).
- Criado `MotorRegras.kt` com desconto real de combustível (`km/L` e `R$/L`) e **prioridade máxima de área de risco** sobre qualquer métrica financeira.
- Criado `ControladorSobreposicao.kt` com card flutuante não bloqueante (`WindowManager`), exibição de lucro líquido + custo de combustível, aviso de área de risco e alerta crítico sonoro/vibratório (`ToneGenerator` + `Vibrator`).
- Integrado o pipeline em `GigFlowAccessibilityService.kt` (incluindo trava de segurança impedindo `autoAccept` quando há risco crítico e dois cenários de simulação em `testOffer`), ajustados padrões BR (`BRL`, `KM`) em `SettingsRepository.kt`, adicionadas telas de configuração de **Veículo/Combustível**, **Áreas de Risco** e botões de teste em `AssistScreen.kt`, e atualizado `applicationId` para `br.com.kiastech.rotasegura` com permissões e `<queries>` brasileiros em `AndroidManifest.xml`, `strings.xml` e `build.gradle.kts`.
- Criado workflow `.github/workflows/android-apk.yml` (JDK 17 + `sdkmanager` nativo do runner + Gradle 9.1.0) para gerar `app-debug.apk` automaticamente via GitHub Actions.
- Implementado sistema de internacionalização (`IdiomaApp.kt`, `SettingsRepository.codigoIdioma`, `res/values-es/strings.xml`, `res/values-en/strings.xml`) com suporte a **`pt-BR` (padrão)**, **`es-ES`** e **`en-US`**, seletor de idioma em **Assistente → Preferências**, tradução de todas as 5 abas, card flutuante (`ControladorSobreposicao.kt`) e alertas por voz (`TextToSpeech`).

### Etapa 4 — Backend REST, Fogo Cruzado & Rede Colaborativa (`backend/` — Laravel 13.x + PHP 8.4 + MySQL Hostinger) [Planejada — Próxima]

#### Diretrizes Arquiteturais e Sugestões de Produto
1. **Agregação no Backend (Offline-First no Mobile):** o aplicativo nunca deve consultar a API do Fogo Cruzado diretamente no momento da corrida. O backend sincroniza periodicamente os dados e disponibiliza um feed leve e já normalizado por `cidade_uf` para cache no SQLite local (preservando resposta `< 10 ms` e operação offline).
2. **Transparência e Conformidade Jurídica / Lojas:** evitar rotular bairros genericamente como "perigosos". O alerta deve sempre carregar **fonte + motivo objetivo + horário** (ex.: *"Fogo Cruzado há 15 min: registro de disparos em [Bairro]"* ou *"3 motoristas reportaram risco recente"*), diferenciando severidade (Crítico vs. Atenção).
3. **Anti-fraude na Rede Colaborativa:** impedir que um único usuário crie alertas falsos ou inflacione contagens por meio de quórum de usuários distintos, rate limiting por conta e botão de contestação comunitária, além de expiração automática (`TTL`).

#### Escopo Técnico Planejado (`Etapa 4A` — Backend)
- **Setup:** Laravel 13.x + Laravel Sanctum (Bearer para mobile, sessão para painel admin), sem dependência obrigatória de Redis/Supervisor (compatível com Cron Job da Hostinger Premium).
- **Migrations e Models (`pt-BR`):**
  - `usuarios`, `zonas_risco_usuario_sinc`, `configuracoes_veiculo_sinc` (conforme spec em `docs/planejamento-rota-segura.md`).
  - `ocorrencias_fogo_cruzado`: cache estruturado da API v2 (`id_externo_fogo_cruzado`, `estado_uf`, `cidade_nome`, `cidade_uf`, `bairro_nome`, `endereco_completo`, `texto_normalizado_bairro`, `texto_normalizado_endereco`, `latitude`, `longitude`, `acao_policial`, `tem_vitima`, `ocorrido_em`, `expira_em`, `dados_brutos_json`).
  - `relatos_risco_comunidade`: evolução da tabela prevista com `tipo_correspondencia`, `nivel_risco_sugerido`, `motivo_categoria` (`TIROTEIO`, `ASSALTO`, `BLOQUEIO`, `AREA_CRITICA`, `OUTRO`), `total_relatos`, `total_contestacoes`, `status_verificacao` (`PENDENTE`, `VERIFICADO`, `REJEITADO`, `EXPIRADO`) e `expira_em`.
  - `votos_relato_comunidade`: `relato_id`, `usuario_id`, `descricao_curta`, `latitude`, `longitude`, `tipo_voto` (`CONFIRMACAO`, `CONTESTACAO`), com índice único `(relato_id, usuario_id)`.
- **Serviços e Scheduler (`app/Servicos/`):**
  - `NormalizadorTextoServico`: espelho da lógica de `NormalizadorTexto.kt` (Unicode NFD, remoção de diacríticos, minúsculas, colapso de espaços).
  - `ClienteFogoCruzadoServico`: login JWT em `POST https://api-service.fogocruzado.org.br/api/v2/auth/login` (credenciais no `.env`), cache de token e polling incremental de `/states`, `/cities` e `/occurrences` usando `X-Last-Update`.
  - Comando `php artisan rota-segura:sincronizar-fogo-cruzado` agendado em `routes/console.php` (a cada 5–10 min) + expiração automática de alertas vencidos.
- **API REST (`/api/v1/...`):**
  - `POST /autenticacao/registrar`, `POST /autenticacao/entrar`, `POST /autenticacao/sair`, `GET /autenticacao/eu`.
  - `GET|PUT /sincronizacao/veiculo` e `GET|POST /sincronizacao/zonas-risco` (upsert por `uuid_zona_local`).
  - `GET /riscos/feed?cidade_uf=...&atualizado_apos=...`: entrega unificada de ocorrências ativas do Fogo Cruzado e relatos comunitários verificados.
  - `POST /riscos/relatos`, `POST /riscos/relatos/{id}/confirmar`, `POST /riscos/relatos/{id}/contestar`.
- **Painel Administrativo Web (Blade):** moderação de relatos (`PENDENTE`/`VERIFICADO`/`REJEITADO`), acompanhamento/disparo manual da sincronização Fogo Cruzado e gestão de contas/planos.

#### Escopo Técnico Planejado (`Etapa 4B` — Integração Android após Backend)
- Criar tabela `zonas_risco_publicas` no `BancoLocal.kt` (com `fonte`, `motivo`, `ocorrido_em`, `expira_em` e opção de silenciamento local pelo motorista).
- Adicionar sincronização em background de `/api/v1/riscos/feed`, exibição da origem/horário no `ControladorSobreposicao.kt` e fluxo no app para o motorista reportar áreas de risco.

#### Expansão Futura de Fontes (Pós-Lançamento / Camada 2)
- Importação mensal de manchas criminais históricas por bairro/horário de portais estaduais (ex.: SSP-SP e ISP-RJ via CKAN) e alertas climáticos/alagamentos de Defesas Civis locais.

### Etapa 5 — Módulo iOS (`ios/` — Swift)
- Estruturar projeto Swift com captura assistida via Atalhos / *Back Tap* + OCR local (*Apple Vision*).
- Implementar normalizador, cálculo financeiro + detector de risco com a mesma regra de negócio do Android e *Geofencing* (`CoreLocation`).

### Etapa 6 — Qualidade, Compilação e Conformidade Lojas
- Configurar SDK Android / Gradle Wrapper ou pipeline de build CI para compilação e testes unitários do parser/normalizador/motor de regras.
- Documentar justificativa oficial de `AccessibilityService` e política de privacidade LGPD para Play Store / App Store.

---

## 6. Pendências, Decisões e Próximos Passos

| Item | Status | Observação / Próxima Ação |
| :--- | :--- | :--- |
| `packageName` oficial do app **GO** | Pendente | Necessário para incluir em `accessibility_service_config.xml`, `strings.xml` e `AndroidManifest.xml` |
| Validação do build APK no GitHub Actions | Concluído | Workflow `Build Android MVP (APK)` compilando `app-debug.apk` com sucesso |
| Testes do MVP em dispositivo Android | Em andamento | APK baixado e em validação funcional pelo responsável |
| Frente escolhida: **Etapa 4 (Backend Laravel)** | Definida | Foco inicial em Fogo Cruzado API v2 + relatos colaborativos de motoristas |
| Credenciais API **Fogo Cruzado** | Pendente (Externo) | Solicitar cadastro e autorização de uso comercial em `https://api.fogocruzado.org.br/` (`FOGO_CRUZADO_EMAIL` / `FOGO_CRUZADO_SENHA`) |
| `Composer` e Banco de Testes local | Pendente (Ambiente) | Instalar `composer` (ou autorizar download com rede) e definir `php8.4-sqlite3` ou container `MySQL` via Docker para rodar `php artisan test` |
| Parâmetros de quórum e TTL | Aguardando confirmação | Validar sugestão inicial: quórum de `3` motoristas distintos (ou moderação 100% manual inicial) e expiração de `6h` (Fogo Cruzado) / `24h` (comunidade) |
| Execução da **Etapa 4A** (Backend) | Próximo passo imediato | Após liberar Composer/banco e confirmar regras, criar projeto Laravel 13 em `backend/`, migrations, integração Fogo Cruzado, endpoints `/api/v1/*`, painel Blade e testes |
| Execução da **Etapa 4B** (Android Sync) | Sequencial à Etapa 4A | Conectar app Android ao `/api/v1/riscos/feed` e adicionar envio de relato colaborativo |
