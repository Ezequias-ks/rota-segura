# Rota Segura — Conformidade Lojas (Play Store / App Store) e LGPD

Documento de apoio para publicação oficial do **Rota Segura** (**Kias Tech — Ezequias Costa de Cerqueira**) na Google Play Store e Apple App Store.

---

## 1. Política de Privacidade e LGPD (Lei nº 13.709/2018)

### 1.1. Dados que NUNCA saem do dispositivo
- O conteúdo bruto das telas dos aplicativos de corrida (**Uber**, **99**, **GO**) lido via `AccessibilityService` (Android) ou `Apple Vision OCR` (iOS) é processado **100% localmente** (*on-device*).
- Nenhum print de tela, texto de passageiro, endereço lido em ofertas ou histórico bruto de chamadas é enviado para servidores externos.

### 1.2. Dados sincronizados opcionalmente (quando o usuário cria conta/faz login)
- **Identificação da conta:** `nome`, `email`, `cidade_uf_padrao`, `status_plano` (`GRATUITO`, `PRO_ATIVO`, `EXPIRADO`).
- **Preferências do veículo:** preço do combustível, consumo (`km/L`), metas líquidas (`R$/km` e `R$/h`).
- **Escudo de zonas de risco:** termos, ruas e bairros cadastrados pelo próprio motorista para backup entre aparelhos.
- **Relatos comunitários (opt-in):** quando o motorista envia voluntariamente um bairro/rua para moderação da Kias Tech.

### 1.3. Direitos do Titular (Exclusão e Controle)
- **Modo Offline:** o motorista pode usar o app sem criar conta ou enviar qualquer dado para a nuvem.
- **Logout Seguro:** ao sair da conta, o usuário escolhe entre manter os dados offline no aparelho ou apagar todos os dados locais.
- **Exclusão de Conta (`DELETE /api/v1/auth/conta`):** remove definitivamente o registro em `usuarios`, tokens Sanctum, zonas sincronizadas e configurações de veículo no MySQL.

---

## 2. Google Play Store — Declaração de `AccessibilityService`

Ao enviar o `.aab` para a Play Console, preencha a **Declaração de Permissões de Acessibilidade** com a justificativa abaixo:

- **Categoria de uso assistivo:** Assistente de leitura e segurança para condutores profissionais com foco em prevenção de acidentes/distração ao volante.
- **Finalidade principal:**
  1. Ler os valores numéricos e nomes de região exibidos em cartões de oferta de tempo limitado, calculando instantaneamente o lucro líquido descontando combustível — evitando que o motorista faça contas manuais enquanto dirige.
  2. Comparar o endereço da oferta contra a lista de áreas de risco cadastrada pelo próprio motorista e emitir alerta visual/sonoro imediato.
- **Escopo estrito:** O `accessibility_service_config.xml` limita a leitura exclusivamente aos pacotes configurados (`com.ubercab.driver`, `com.taxis99`, `com.app99.driver` e pacote oficial do GO quando adicionado).
- **Automação opt-in:** Aceite/recusa automáticos vêm **desligados por padrão** e exigem ativação explícita do motorista, nunca sendo executados em zonas de risco críticas.
- **Vídeo de demonstração exigido pelo Google:** Grave um vídeo curto (30–60s) mostrando:
  1. A tela de consentimento e ativação manual da acessibilidade dentro do Rota Segura;
  2. O card flutuante aparecendo sobre uma tela de oferta simulada (botões **"Testar oferta"** e **"Testar alerta de área de risco"**) sem bloquear os botões nativos.

---

## 3. Apple App Store — Notas de Revisão (App Review)

- **Privacidade e Sandbox:** O app iOS não tenta acessar telas de terceiros em segundo plano. A análise de ofertas utiliza captura assistida via **Apple Shortcuts / Back Tap (Toque Atrás)** ou seleção manual de screenshot com **Apple Vision OCR on-device**.
- **Localização (`Always` / `WhenInUse`):** Utilizada exclusivamente para cercas virtuais (`CoreLocation` Geofencing) que alertam o motorista ao se aproximar de áreas de risco cadastradas por ele próprio durante o turno ativo.
- **Conta de Teste para Revisores:** Forneça no campo *App Review Information* um e-mail/senha de motorista de teste criado no banco da Hostinger (ou informe que também existe o botão **"Continuar sem conta (Modo Offline)"**).
