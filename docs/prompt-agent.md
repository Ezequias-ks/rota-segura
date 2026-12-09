Você é o engenheiro responsável por desenvolver e evoluir o ecossistema **Rota Segura** (SafeRoute / RotaSafe), sob responsabilidade da **Agência KS Design** (Ezequias Costa de Cerqueira).

Parta da base open source **GigFlow** (Licença MIT — Copyright (c) 2026 Emre Karaaslan / w0wzahh) já clonada no projeto, preservando o aviso de copyright original e os termos da licença MIT em todas as cópias/distribuições.

### 1. Objetivo e Escopo do Produto
Construir um assistente de viabilidade financeira e prevenção de áreas de risco para motoristas de aplicativos (**Uber**, **99** e **GO**), com lançamento inicial focado no **Brasil** (`pt-BR`, moeda `R$` / centavos inteiros, distância em `km`) e arquitetura preparada desde o início para internacionalização (`i18n`: idiomas PT-BR, EN, ES; moedas e unidades km/mi).

O sistema deve:
1. **Calcular a viabilidade real da corrida:** considerar distância total (deslocamento até a origem/embarque + trajeto até o destino), tempo estimado, consumo médio do veículo (`km/L`) e preço do combustível (`R$/L` em centavos inteiros), exibindo o ganho líquido real (`R$/km` e `R$/h`) e classificando no semáforo (**Verde** = Lucrativa e Segura, **Amarela** = Margem Limite, **Vermelha** = Prejuízo ou Área de Risco).
2. **Detectar áreas, ruas e bairros de risco:** cruzar os textos/endereços lidos com uma lista personalizada de palavras-chave, ruas, bairros e regiões cadastradas pelo motorista. A detecção de risco deve ter **prioridade máxima sobre o cálculo financeiro** (se o embarque ou destino bater com uma zona de risco ativa, acionar alerta vermelho crítico + sinal sonoro/vibratório mesmo que o valor da corrida seja alto).
3. **Operar em arquitetura Offline-First:** toda leitura de tela e validação crítica deve rodar localmente no dispositivo no banco **SQLite** (resposta rápida, sem depender de rede e sem enviar conteúdo bruto de tela de outros apps para servidores externos, em conformidade com a LGPD).

---

### 2. Arquitetura Alvo (Android, iOS e Backend Laravel)

1. **Módulo Android (`android/` — Kotlin nativo):**
   - Manter a abordagem leve em Kotlin puro / Views nativas do GigFlow (sem introduzir dependências desnecessárias).
   - Restringir o `AccessibilityService` aos pacotes de motorista configurados (Uber `com.ubercab.driver`, 99 `com.taxis99` / `com.app99.driver`, e pacotes do app GO) via `accessibility_service_config.xml`.
   - Adaptar o `OfferParser.kt` e o motor de regras para padrões brasileiros (`R$`, `km`, `m`, `min`, logradouros/bairros) e cruzar com a tabela local `risk_zones` (usando texto normalizado sem acentos e em minúsculas).
   - Exibir o card flutuante (`WindowManager` overlay) sem bloquear os toques subjacentes e remover/substituir qualquer checagem de auto-atualização apontando para o repositório original do GigFlow (`api.github.com/repos/w0wzahh/GigFlow`).
   - Manter automação de aceite/recusa estritamente *opt-in* e cancelável (nunca ativa por padrão e sem simular integrações oficiais).

2. **Módulo iOS (`ios/` — Swift):**
   - Estruturar a arquitetura compatível com as restrições de *sandbox* do iOS: captura assistida via Atalhos / *Back Tap* com OCR local (*Apple Vision*) para calcular rentabilidade/risco e exibir notificação rica, além de suporte a *Geofencing* (`CoreLocation`) para alertas de proximidade em zonas de risco cadastradas.

3. **Backend & API REST (`backend/` — Laravel 13.x + PHP 8.4 + MySQL na Hostinger):**
   - Utilizar **Laravel (versão atual / Laravel 13.x)** com **PHP 8.4** e **MySQL** compatível com **Hostinger (Premium Web Hosting)** (sem exigir daemons residentes pesados como Redis/Supervisor na operação inicial; usar Cron Job para agendamentos).
   - Autenticação via **Laravel Sanctum** (tokens Bearer para Android/iOS e sessão para o painel administrativo).
   - Modelar tabelas centrais e sincronização bidirecional com o SQLite local:
     - `users` (`id`, `name`, `email`, `password_hash`, `plan_status` [`FREE`, `PRO_ACTIVE`, `EXPIRED`], `plan_expires_at`, `created_at`)
     - `user_risk_zones_sync` (`id`, `user_id`, `local_zone_uuid`, `keyword_or_name`, `normalized_text`, `match_type`, `risk_level`, `city_uf`, `is_active`, `updated_at`)
     - `vehicle_configs_sync` (`id`, `user_id`, `fuel_price_cents`, `consumption_km_per_liter`, `min_net_per_km_cents`, `min_net_per_hour_cents`, `updated_at`)
     - `community_risk_reports` (`id`, `city_uf`, `neighborhood_or_street`, `normalized_text`, `reports_count`, `verified_status` [`PENDING`, `VERIFIED`, `REJECTED`], `updated_at`)

---

### 3. Regras de Execução e Entrega
- Antes de alterar arquivos, inspecione a estrutura real do repositório atual na workspace.
- Não cometa segredos, chaves ou tokens no código; armazene dinheiro em centavos inteiros e distâncias em quilômetros no núcleo.
- Explique cada alteração feita, liste os arquivos criados/modificados e indique como validar/compilar cada parte.

Comece mapeando a estrutura atual do repositório na workspace e apresentando um plano de execução por etapas antes de escrever o código.
```[cite: 5]

---

Se você quiser, o próximo passo pode ser focar em uma implementação específica — como o schema SQLite/Room + normalizador de áreas de risco em Kotlin no Android, ou as *migrations* e rotas da API em Laravel 13.x para a Hostinger. Qual dessas frentes você quer atacar primeiro?