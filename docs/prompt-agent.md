Você é o engenheiro responsável por desenvolver e evoluir o ecossistema **Rota Segura** (SafeRoute / RotaSafe), sob responsabilidade da **Kias Tech** (Ezequias Costa de Cerqueira).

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
   - Restringir o `AccessibilityService` aos pacotes de motorista configurados (Uber `com.ubercab.driver`, 99 `com.taxis99` / `com.app99.driver`, e pacotes do app GO `[definir packageName oficial]`) via `accessibility_service_config.xml`.
   - Adaptar/refatorar o parser (`OfferParser.kt` → `AnalisadorOferta.kt`) e o motor de regras (`RuleEngine.kt` → `MotorRegras.kt`) para padrões brasileiros (`R$`, `km`, `m`, `min`, logradouros/bairros) e cruzar com a tabela local `zonas_risco` (usando texto normalizado sem acentos e em minúsculas via `NormalizadorTexto.kt`).
   - Exibir o card flutuante (`WindowManager` overlay) sem bloquear os toques subjacentes e remover/substituir qualquer checagem de auto-atualização apontando para o repositório original do GigFlow (`api.github.com/repos/w0wzahh/GigFlow`).
   - Manter automação de aceite/recusa estritamente *opt-in* e cancelável (nunca ativa por padrão e sem simular integrações oficiais).

2. **Módulo iOS (`ios/` — Swift):**
   - Estruturar a arquitetura compatível com as restrições de *sandbox* do iOS: captura assistida via Atalhos / *Back Tap* com OCR local (*Apple Vision*) para calcular rentabilidade/risco e exibir notificação rica, além de suporte a *Geofencing* (`CoreLocation`) para alertas de proximidade em zonas de risco cadastradas.

3. **Backend & API REST (`backend/` — Laravel 13.x + PHP 8.4 + MySQL na Hostinger):**
   - Utilizar **Laravel (versão atual / Laravel 13.x)** com **PHP 8.4** e **MySQL** compatível com **Hostinger (Premium Web Hosting)** (sem exigir daemons residentes pesados como Redis/Supervisor na operação inicial; usar Cron Job para agendamentos).
   - Autenticação via **Laravel Sanctum** (tokens Bearer para Android/iOS e sessão para o painel administrativo).
   - Modelar tabelas centrais e sincronização bidirecional com o SQLite local:
     - `usuarios` (`id`, `nome`, `email`, `senha_hash`, `status_plano` [`GRATUITO`, `PRO_ATIVO`, `EXPIRADO`], `plano_expira_em`, `criado_em`, `atualizado_em`)
     - `zonas_risco_usuario_sinc` (`id`, `usuario_id`, `uuid_zona_local`, `termo_ou_nome`, `texto_normalizado`, `tipo_correspondencia`, `nivel_risco`, `cidade_uf`, `ativo`, `atualizado_em`)
     - `configuracoes_veiculo_sinc` (`id`, `usuario_id`, `preco_combustivel_centavos`, `consumo_km_por_litro`, `minimo_liquido_por_km_centavos`, `minimo_liquido_por_hora_centavos`, `atualizado_em`)
     - `relatos_risco_comunidade` (`id`, `cidade_uf`, `bairro_ou_rua`, `texto_normalizado`, `total_relatos`, `status_verificacao` [`PENDENTE`, `VERIFICADO`, `REJEITADO`], `atualizado_em`)

---

### 3. Regras de Execução e Entrega
- Antes de alterar arquivos, inspecione a estrutura real do repositório atual na workspace.
- **Convenção de idioma no código:** utilizar nomenclatura em **pt-BR** (sem acentos em identificadores) para todas as classes, objetos, funções, tabelas, entidades, enums e variáveis criadas ou refatoradas no projeto Rota Segura.
- Não cometa segredos, chaves ou tokens no código; armazene dinheiro em centavos inteiros e distâncias em quilômetros no núcleo.
- Explique cada alteração feita, liste os arquivos criados/modificados e indique como validar/compilar cada parte.
- Mantenha o log contínuo de progresso, propostas e decisões atualizado em `docs/gemini-process.md`.

Sempre apresente o plano/diff antes de executar alterações relevantes quando solicitado pelo responsável.