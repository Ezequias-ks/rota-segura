# Minhas Tarefas — Guia Passo a Passo (Rota Segura)

Este guia reúne **tudo o que você (Ezequias / Kias Tech) precisa fazer** manualmente na sua infraestrutura, contas das lojas e aparelho físico para colocar o ecossistema completo (**Backend Laravel + Android + iOS**) em produção.

---

## Tarefa 1 — Subir o Backend Laravel 13 na Hostinger (PHP 8.4 + MySQL)

1. **Criar o Banco de Dados MySQL no hPanel da Hostinger:**
   - Acesse **hPanel → Bancos de Dados → Gerenciamento**.
   - Crie um banco (ex.: `u123456_rotasegura`), um usuário MySQL e anote **Host**, **Banco**, **Usuário** e **Senha**.

2. **Selecionar PHP 8.4 na Hostinger:**
   - No hPanel, vá em **Avançado → Configuração PHP** e selecione **PHP 8.4** para o domínio/subdomínio da API (ex.: `api.rotasegura.kiastech.com.br`).

3. **Enviar os arquivos da pasta `backend/`:**
   - Envie o conteúdo de `backend/` via SSH/Git ou Gerenciador de Arquivos para uma pasta acima ou paralela ao `public_html` (ex.: `domains/api.rotasegura.kiastech.com.br/backend/`).
   - Aponte a raiz do subdomínio (Document Root) para `.../backend/public` (ou copie o conteúdo de `backend/public/` para `public_html` ajustando os caminhos em `index.php`).

4. **Instalar dependências e configurar o `.env` via SSH:**
   ```bash
   cd ~/domains/api.rotasegura.kiastech.com.br/backend
   cp .env.example .env
   composer install --no-dev --optimize-autoloader
   php artisan key:generate
   ```
   - Edite o `.env` preenchendo:
     - `APP_URL=https://api.rotasegura.kiastech.com.br`
     - `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`
     - `ADMIN_INICIAL_EMAIL` e `ADMIN_INICIAL_SENHA` (para criar seu acesso Admin)

5. **Rodar as Migrations e o Seeder inicial:**
   ```bash
   php artisan migrate --force
   php artisan db:seed --force
   php artisan config:cache
   php artisan route:cache
   ```
   - **Teste rápido:** abra `https://api.rotasegura.kiastech.com.br/api/v1/saude` (deve retornar JSON `{"status":"ok", ...}`) e `https://api.rotasegura.kiastech.com.br/admin/entrar` para entrar no Painel Admin.
   - **Segurança:** após o primeiro login no painel admin, troque a senha do administrador e remova `ADMIN_INICIAL_SENHA` do `.env`.

6. **Configurar o Cron Job na Hostinger (expiração automática de planos):**
   - No hPanel, vá em **Avançado → Cron Jobs**.
   - Crie um Cron Job com frequência **A cada minuto (`* * * * *`)**:
     ```bash
     cd /home/SEU_USUARIO/domains/api.rotasegura.kiastech.com.br/backend && php artisan schedule:run >> /dev/null 2>&1
     ```

---

## Tarefa 2 — Conferir a URL da API nos Apps (Android e iOS)

1. **Padrão já configurado nos apps:**
   - Tanto `SessaoUsuario.kt` (Android) quanto `SessaoUsuario.swift` (iOS) usam `https://api.rotasegura.kiastech.com.br` como padrão.
2. **Se você usar outro domínio na Hostinger:**
   - Atualize `URL_PADRAO_API` em:
     - [SessaoUsuario.kt](file:///C:/Users/ezeks/Documents/Agencia%20KS%20Design/Apps/01-clientes%202026/rota-segura/rota-segura/android/app/src/main/java/br/com/kiastech/rotasegura/nucleo/SessaoUsuario.kt)
     - [SessaoUsuario.swift](file:///C:/Users/ezeks/Documents/Agencia%20KS%20Design/Apps/01-clientes%202026/rota-segura/rota-segura/ios/Sources/RotaSeguraApp/Persistencia/SessaoUsuario.swift)
   - *Dica para testes sem recompilar:* na própria tela de Login do Android e do iOS, clique em **"Servidor API"** para apontar para seu domínio ou para `http://10.0.2.2:8000` (emulador local).

---

## Tarefa 3 — Descobrir e Incluir o `packageName` Oficial do App GO (Android)

> Atualmente estão configurados **Uber** (`com.ubercab.driver`) e **99** (`com.taxis99`, `com.app99.driver`). Falta apenas o identificador exato do app **GO** motorista instalado no seu aparelho.

1. Com o app **GO Motorista** instalado no celular Android e depuração USB ativa (ou usando um app como *App Inspector* na Play Store):
   ```bash
   adb shell pm list packages | findstr -i go
   ```
2. Copie o pacote exato (ex.: `br.com.go...`) e adicione em **3 arquivos** do Android:
   - `android/app/src/main/res/xml/accessibility_service_config.xml` (`android:packageNames`)
   - `android/app/src/main/AndroidManifest.xml` (`<queries>`)
   - `android/app/src/main/res/values/strings.xml`, `values-en/strings.xml`, `values-es/strings.xml` (`watched_packages`)
   - `android/app/src/main/java/app/gigflow/driver/ui/AssistScreen.kt` (`watchedApps`)
   - `android/app/src/main/java/br/com/kiastech/rotasegura/nucleo/BancoLocal.kt` (`pacotesPadrao`)

---

## Tarefa 4 — Testar o Fluxo Completo no Celular Android + Gerar Build de Produção

1. **Baixar o novo APK atualizado no GitHub Actions:**
   - Após o push desta entrega, acesse **GitHub → Actions → Build Android MVP (APK)** e baixe o artifact `rota-segura-mvp-debug-apk`.
2. **Testar todo o fluxo de Entrada e Saída no aparelho:**
   - **Entrada:** abrir o app → testar **Criar conta** → verificar se entra no **Onboarding (Primeiros passos)** → confirmar acesso ao Painel com seu nome e badge `PRO`.
   - **Offline-First:** desligar Wi-Fi/4G → testar **Assistente → Testar oferta** e **Testar alerta de área de risco** → confirmar que avalia combustível + risco em `< 10 ms`.
   - **Sincronização:** religar internet → cadastrar uma rua em **Áreas de Risco** → tocar em **Sincronizar agora** → conferir no Painel Admin Web (`https://.../admin`) se o motorista e a zona apareceram no MySQL.
   - **Saída operacional:** tocar em **Encerrar turno e pausar assistente** → confirmar que para o GPS e pausa o monitoramento.
   - **Logout:** tocar em **Sair da conta (Logout)** → testar saída mantendo dados locais e saída limpando dados → confirmar volta imediata para a tela de Login.
3. **Quando for publicar na Google Play Store (Release `.aab`):**
   - Gerar sua keystore de assinatura (`keytool -genkey -v -keystore rotasegura-release.jks ...`) **fora do repositório** (nunca commitar `.jks`).
   - Configurar `signingConfigs` de release no `android/app/build.gradle.kts` usando variáveis de ambiente / `keystore.properties` ignorado no `.gitignore`.
   - Gerar o bundle: `gradle :app:bundleRelease` e enviar para a Play Console usando os textos de `docs/conformidade-lojas-lgpd.md`.

---

## Tarefa 5 — Compilar, Assinar e Configurar o App iOS (Mac + Xcode)

1. **Pré-requisitos:** um Mac (ou Mac na nuvem) com **Xcode 15+**, conta **Apple Developer Program** e `xcodegen` (`brew install xcodegen`).
2. **Gerar o projeto Xcode e abrir:**
   ```bash
   cd ios
   xcodegen generate
   open RotaSegura.xcodeproj
   ```
3. **Configurar assinatura (Signing & Capabilities):**
   - Selecione o target **RotaSegura** → **Signing & Capabilities** → escolha seu **Team** da Apple Developer.
   - Adicione a capability **Push Notifications / Time Sensitive Notifications** se desejar alertas críticos mais destacados.
4. **Configurar o Back Tap (Toque Atrás) no iPhone de teste:**
   - Crie um Atalho no app **Atalhos (Shortcuts)** do iOS: *Tirar Captura de Tela* → *Analisar Corrida no Rota Segura* (passando a captura ao `AtalhoAnaliseIntent`).
   - Vá em **Ajustes → Acessibilidade → Toque → Tocar Atrás → Toque Duplo** e selecione esse atalho.
5. **Enviar para TestFlight / App Store:**
   - **Product → Archive → Distribute App → App Store Connect**, anexando as notas de revisão de `docs/conformidade-lojas-lgpd.md`.

---

## Tarefa 6 — Publicar Política de Privacidade e Termos de Uso

1. Hospede uma página simples em `https://rotasegura.kiastech.com.br/privacidade` e `.../termos` usando o conteúdo de `docs/conformidade-lojas-lgpd.md` (seção LGPD).
2. Informe esses dois links na **Google Play Console** e na **App Store Connect** antes de enviar para revisão.
