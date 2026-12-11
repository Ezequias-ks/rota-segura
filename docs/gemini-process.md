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
- **Ferramentas detectadas localmente:**
  - `PHP 8.2.33` *(atenção: docs especificam Laravel 13.x + PHP 8.4)*
  - `Composer 2.8.10`
  - `OpenJDK 22`
  - `Node.js v20.19.5`
  - `Gradle` / `ANDROID_HOME` / `ANDROID_SDK_ROOT`: não configurados neste terminal *(sem compilação Android local até configuração do SDK)*.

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

### Etapa 3.5 — Login, Fluxo Completo de Entrada/Saída e Testes Android (Concluída)
- Implementado fluxo completo de entrada e saída no Android: `SessaoUsuario.kt`, `ClienteApiRotaSegura.kt` (`HttpURLConnection` + Sanctum), `TelaAutenticacao.kt` (Login, Criar Conta, Modo Offline-First, configuração de servidor API), `TelaBoasVindas.kt` (Onboarding guiado em 3 etapas) e `network_security_config.xml`.
- Atualizado `BancoLocal.kt` (versão 2 com exclusão lógica `excluida`, merge bidirecional `aplicarSincronizacaoServidor`, importação comunitária e `limparDadosUsuario`).
- Integrado em `MainActivity.kt`, `AssistScreen.kt` (Conta & Plano, Sincronizar agora, Alertas da Comunidade, Encerrar turno operacional e Logout com escolha de manter ou limpar dados) e `DashboardScreen.kt`.
- Criados testes unitários (`NormalizadorTextoTest.kt`, `AnalisadorOfertaTest.kt`, `MotorRegrasTest.kt`) e atualizado `.github/workflows/android-apk.yml` para rodar `:app:testDebugUnitTest`.

### Etapa 4 — Backend REST & Painel Admin (`backend/` — Laravel 13.x + PHP 8.4 + MySQL Hostinger) (Concluída)
- Estruturado backend completo Laravel 13.x com Sanctum Bearer (`AutenticacaoController.php`, `SincronizacaoController.php`, `ComunidadeController.php`), rate limiting (`AppServiceProvider.php`) e comando `rotasegura:expirar-planos` agendado diariamente.
- Criadas migrations e models em `pt-BR`: `usuarios` (`Usuario`), `zonas_risco_usuario_sinc` (`ZonaRiscoUsuarioSinc`), `configuracoes_veiculo_sinc` (`ConfiguracaoVeiculoSinc`), `relatos_risco_comunidade` (`RelatoRiscoComunidade`) + tabelas de infraestrutura Hostinger (sessão/cache/fila em MySQL).
- Criado Painel Administrativo Web (`/admin`) com login de sessão (`GarantirAdminMiddleware`), visão geral de métricas, gestão de planos de motoristas e moderação de relatos comunitários.
- Criados testes Feature (`AutenticacaoApiTest`, `SincronizacaoApiTest`, `ComunidadeApiTest`, `PainelAdminTest`) e workflow `.github/workflows/backend-tests.yml`, além de validação sintática (`php -l`) em todos os arquivos PHP.

### Etapa 5 — Módulo iOS (`ios/` — Swift / SwiftUI) (Concluída)
- Estruturado pacote `RotaSeguraCore` (`Package.swift`) com `IdiomaApp.swift`, `ModelosRota.swift`, `NormalizadorTexto.swift`, `AnalisadorOferta.swift`, `MotorRegras.swift` e testes `XCTest` (`RotaSeguraCoreTests.swift`) + workflow `.github/workflows/ios-swift-tests.yml`.
- Implementado app SwiftUI (`ios/Sources/RotaSeguraApp/` + `project.yml`) com `BancoLocalSQLite.swift` (SQLite3 nativo), `SessaoUsuario.swift`, `ClienteApiRotaSegura.swift`, `LeitorTelaVision.swift` (OCR on-device), `AtalhoAnaliseIntent.swift` (Back Tap / Atalhos), `GerenciadorCercasRisco.swift` (Geofencing), `NotificadorRisco.swift` e telas completas de Login, Onboarding, Painel, Zonas de Risco e Conta/Saída.

### Etapa 6 — Qualidade, Compilação e Conformidade Lojas (Concluída)
- Documentada política LGPD, justificativa oficial de `AccessibilityService` para Play Store e notas de revisão da App Store em `docs/conformidade-lojas-lgpd.md`.
- Criado guia prático passo a passo das tarefas manuais do responsável em `docs/minhas-tarefas-passo-a-passo.md`.

---

## 6. Pendências e Ações Manuais do Responsável

| Item | Status | Observação |
| :--- | :--- | :--- |
| `packageName` oficial do app **GO** | Pendente (ação do usuário) | Passo a passo detalhado na Tarefa 3 de `docs/minhas-tarefas-passo-a-passo.md` |
| Deploy do `backend/` na Hostinger (PHP 8.4 + MySQL + Cron) | Pronto para executar | Passo a passo na Tarefa 1 de `docs/minhas-tarefas-passo-a-passo.md` |
| Validação CI (Android / Backend / iOS) após push | Pronto para disparar | Workflows configurados em `.github/workflows/` |
| Build release Play Store (`.aab`) e App Store (`.ipa` via Xcode) | Pronto para executar | Tarefas 4 e 5 de `docs/minhas-tarefas-passo-a-passo.md` |
