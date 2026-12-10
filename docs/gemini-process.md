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

### Etapa 4 — Backend REST & Painel (`backend/` — Laravel 13.x + PHP 8.4 + MySQL Hostinger) [Próxima]
- Inicializar projeto Laravel 13.x com Laravel Sanctum (Bearer para mobile, sessão para painel admin).
- Implementar migrations e models em `pt-BR`: `Usuario` (`usuarios`), `ZonaRiscoUsuarioSinc` (`zonas_risco_usuario_sinc`), `ConfiguracaoVeiculoSinc` (`configuracoes_veiculo_sinc`), `RelatoRiscoComunidade` (`relatos_risco_comunidade`).
- Endpoints de autenticação, sincronização bidirecional offline-first, rate limiting e agendamento via Cron Job (Hostinger Premium).

### Etapa 5 — Módulo iOS (`ios/` — Swift)
- Estruturar projeto Swift com captura assistida via Atalhos / *Back Tap* + OCR local (*Apple Vision*).
- Implementar normalizador, cálculo financeiro + detector de risco com a mesma regra de negócio do Android e *Geofencing* (`CoreLocation`).

### Etapa 6 — Qualidade, Compilação e Conformidade Lojas
- Configurar SDK Android / Gradle Wrapper ou pipeline de build CI para compilação e testes unitários do parser/normalizador/motor de regras.
- Documentar justificativa oficial de `AccessibilityService` e política de privacidade LGPD para Play Store / App Store.

---

## 6. Pendências e Decisões Aguardando Aprovação

| Item | Status | Observação |
| :--- | :--- | :--- |
| `packageName` oficial do app **GO** | Pendente | Necessário para incluir em `accessibility_service_config.xml`, `strings.xml` e `AndroidManifest.xml` |
| Validação do build APK no GitHub Actions | Concluído | Workflow `Build Android MVP (APK)` compilando `app-debug.apk` com sucesso |
| Testes do MVP em dispositivo Android | Em andamento | APK baixado e em validação funcional pelo responsável |
| Próxima frente (Etapa 4 Backend vs. Etapa 5 iOS) | Aguardando decisão | Será enviado o diff completo antes de qualquer aplicação |
| PHP local (`8.2.33` vs. `8.4`) | Atenção | Para rodar Laravel 13 localmente será necessário PHP 8.4 |
