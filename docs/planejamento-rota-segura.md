# **Rota Segura (SafeRoute / RotaSafe) — Documentação Oficial do Produto**

Especificação funcional, arquitetura multiplataforma e diretrizes de conformidade jurídica do produto.

| Parâmetro | Detalhes do Projeto |
| :---- | :---- |
| **Responsável / Organização** | Kias Tech (Ezequias Costa de Cerqueira) |
| **Base Tecnológica** | Derivado do projeto open source GigFlow (Licença MIT — Copyright (c) 2026 Emre Karaaslan / w0wzahh) |
| **Plataformas Alvo** | Android (nativo em Kotlin) e iOS (Swift / Arquitetura híbrida adaptada) |
| **Mercados** | Lançamento inicial no Brasil (PT-BR, R\$, km) com suporte nativo a internacionalização (i18n) |

# **1\. Visão Geral e Proposta de Valor**

O **Rota Segura** é um assistente inteligente de viabilidade financeira e segurança viária para motoristas de aplicativos (Uber, 99, GO e plataformas de entrega). O sistema analisa em tempo real os cartões de chamada na tela do motorista, calcula o lucro líquido considerando distância total (origem e destino) e custo de combustível, cruzando os endereços com uma lista personalizada de regiões, bairros e ruas de risco cadastradas pelo condutor.

## **Diferenciais Competitivos**

* **Semáforo Inteligente de Viabilidade:** Classifica corridas instantaneamente em Verde (Lucrativa e Segura), Amarela (Margem Limite) e Vermelha (Prejuízo ou Área de Risco).  
* **Cálculo Real de Combustível:** O motorista parametriza o consumo médio do veículo (km/L) e o preço atual do combustível (R\$/L). O sistema calcula os custos operacionais diretos antes de exibir o ganho líquido por km e por hora estimada.  
* **Escudo de Áreas de Risco (Palavras-chave e Cercas):** Sobrepõe qualquer métrica de atratividade financeira. Caso o embarque ou destino coincida com termos restritos cadastrados, o alerta crítico vermelho acompanhado de sinal sonoro e vibratório é acionado de imediato.  
* **Arquitetura Internacionalizável (i18n):** Estrutura modular preparada desde o núcleo para múltiplos idiomas (PT-BR, EN, ES), moedas (BRL, USD, EUR) e sistemas de medição (métrico e imperial).

# **2\. Arquitetura Multiplataforma (Android e iOS)**

## **2.1. Módulo Android (Nativo — Kotlin)**

* **Base de Código:** Construído sobre o núcleo do GigFlow (`android/`), implementado em Kotlin puro com componentes nativos para assegurar alta performance de execução e impacto mínimo no ciclo de bateria.  
* **Leitura de Tela (`AccessibilityService`):** Operação isolada e com escopo estrito aos pacotes `com.ubercab.driver` (Uber), `com.taxis99` / `com.app99.driver` (99) e os identificadores oficiais do aplicativo GO.  
* **Motor de Expressões Regulares (`AnalisadorOferta.kt`, derivado de `OfferParser.kt`):** Localizado para interpretação de padrões monetários brasileiros (`R$`), distâncias fracionadas (`km` e `m`), janelas de tempo (`min`) e isolamento de strings de logradouros/bairros.  
* **Card Flutuante (`WindowManager` Overlay):** Interface não intrusiva renderizada em sobreposição às aplicações de transporte, mantendo os eventos de toque transitáveis e priorizando os avisos do motor de segurança.  
* **Banco de Dados Local (SQLite Nativo / `SQLiteOpenHelper`):** Persistência integral no dispositivo em SQLite puro (mantendo a arquitetura enxuta sem dependências extras herdada do GigFlow) para regras por aplicativo, histórico de turnos, parâmetros de consumo do veículo e termos de risco, garantindo operação 100% offline.

## **2.2. Estratégia para iOS (Apple iOS)**

Diante das restrições de sandbox do ecossistema iOS — que impedem a inspeção direta da árvore de acessibilidade entre aplicativos de terceiros —, a versão Apple utiliza um fluxo estrutural complementar:

* **Atalhos \+ Captura de Tela / OCR On-Device (Apple Vision Framework):** Acionamento via gesto de acessibilidade (*Back Tap* / Toque Atrás) ou botão de ação configurado. O sistema processa o frame de tela localmente via OCR e exibe uma Notificação Rica contextual com a análise de rentabilidade e detecção de riscos.  
* **Modo Copiloto e Mapa de Zonas de Risco:** Monitoramento ativo da jornada por GPS, consolidação de receitas/despesas operacionais e acionamento de alertas de proximidade (`CoreLocation` Geofencing) ao aproximar-se de perímetros restritos pré-configurados.

## **2.3. Backend, API REST e Banco de Dados em Nuvem (Hostinger Premium Web Hosting)**

* **Stack Tecnológica Oficial (Backend):** Framework **Laravel (versão atual — Laravel 13.x)** rodando sobre **PHP 8.4** e banco de dados relacional **MySQL** gerenciado na infraestrutura de hospedagem **Hostinger (Premium Web Hosting)**.  
* **Justificativa Arquitetural (ADR):** A escolha do Laravel 13.x fundamenta-se nos seguintes direcionadores:  
  * **Sinergia Kias Tech:** Padronização com a base técnica já dominada pela equipe da Kias Tech, promovendo reuso acelerado de componentes de autenticação, filas leves, validações via `FormRequest` e modelagem com Eloquent ORM.  
  * **Autenticação com Laravel Sanctum:** Emissão e revogação de tokens Bearer leves para as aplicações mobile (Android e iOS) aliada à segurança baseada em cookies/sessões para o Painel Administrativo Web.  
  * **API Resources e Migrations:** Serialização padronizada de endpoints e controle versionado de schema, assegurando estrita paridade de estruturas e tipos entre a base em nuvem MySQL e o SQLite local dos dispositivos móveis.  
  * **Compatibilidade com Hostinger Premium:** Proteção com Rate Limiting nativo, agendamento de rotinas operacionais (`Schedule` disparado via Cron Job do painel Hostinger para controle e expiração de assinaturas) e arquitetura enxuta, sem dependência mandatória inicial de daemons residentes (Redis/Supervisor).  
* **Arquitetura Híbrida (SQLite Local vs. MySQL Hostinger):** O aplicativo móvel (Android/iOS) mantém o SQLite local como repositório primário de execução crítica, assegurando tempo de resposta inferior a 10 ms no instante do toque da oferta de corrida, garantindo funcionalidade total mesmo sem conexão de dados ou em áreas de sombra de sinal. O MySQL na Hostinger opera como camada central de sincronização, inteligência colaborativa e controle de acesso via API REST autenticada (HTTPS com tokens JWT/Bearer).  
* **Autenticação e Assinaturas:** Gerenciamento do ciclo de vida dos motoristas, controle de licenças e validação de planos de assinatura comercial.  
* **Backup e Sincronização em Nuvem:** Persistência remota das configurações de veículo, termos de áreas de risco e histórico de turnos, viabilizando transição transparente entre aparelhos e interoperabilidade entre plataformas Android e iOS.  
* **Base Colaborativa de Áreas de Risco (Opcional/Moderada):** Módulo comunitário onde condutores reportam ocorrências e regiões críticas de suas cidades para atualização de alertas regionais supervisionados e auditados.  
* **Painel Administrativo Web:** Interface restrita da Kias Tech para controle de assinantes, monitoramento de métricas operacionais e parametrização geral do ecossistema.

# **3\. Modelo de Dados (Híbrido: SQLite Local \+ MySQL Hostinger)**

## **Tabela `zonas_risco` (Áreas e Palavras-chave de Risco)**

| Campo | Tipo | Descrição |
| :---- | :---- | :---- |
| `id` | INTEGER PRIMARY KEY | Identificador único incremental |
| `uuid_zona_local` | TEXT UNIQUE | UUID estável no dispositivo para sincronização bidirecional com o MySQL |
| `termo_ou_nome` | TEXT | Nome do bairro, rua, comunidade ou ponto de referência |
| `texto_normalizado` | TEXT | String sem caracteres diacríticos e em caixa baixa para indexação rápida |
| `tipo_correspondencia` | TEXT | Tipo de correspondência (`RUA_EXATA`, `BAIRRO`, `PALAVRA_CHAVE`) |
| `nivel_risco` | INTEGER | Nível de perigo (1 \= Atenção / Alerta Amarelo, 2 \= Evitar / Alerta Vermelho Crítico) |
| `cidade_uf` | TEXT | Cidade/UF de referência da regra (ex.: `Salvador/BA`) |
| `ativo` | BOOLEAN | Flag de ativação da regra |
| `atualizado_em` | INTEGER | Timestamp (epoch ms) da última alteração local |
| `sincronizado` | INTEGER | Flag de sincronização pendente (`0`) ou sincronizada (`1`) com a nuvem |

## **Tabela `configuracao_combustivel_veiculo` (Parâmetros de Combustível e Meta)**

| Campo | Tipo | Descrição |
| :---- | :---- | :---- |
| `id` | INTEGER PRIMARY KEY | Identificador único de configuração |
| `preco_combustivel_centavos` | INTEGER | Custo do litro expresso em centavos inteiros |
| `consumo_km_por_litro` | REAL | Eficiência média de consumo declarada (km/L) |
| `minimo_liquido_por_km_centavos` | INTEGER | Patamar mínimo de rendimento líquido esperado por km |
| `minimo_liquido_por_hora_centavos` | INTEGER | Patamar mínimo de rendimento líquido esperado por hora |
| `atualizado_em` | INTEGER | Timestamp (epoch ms) da última alteração local |
| `sincronizado` | INTEGER | Flag de sincronização pendente (`0`) ou sincronizada (`1`) com a nuvem |

## **Tabela `regras_aplicativos` (Regras por Plataforma)**

| Campo | Tipo | Descrição |
| :---- | :---- | :---- |
| `nome_pacote` | TEXT PRIMARY KEY | Identificador do pacote do aplicativo monitorado |
| `nome_exibicao_app` | TEXT | Identificador amigável de exibição (Uber, 99, GO) |
| `habilitado` | BOOLEAN | Status de monitoramento da plataforma |
| `minimo_km_personalizado_centavos` | INTEGER | Parâmetro customizado de corte financeiro por km para a plataforma |

## **3.4. Tabelas Centrais no MySQL (Hostinger Premium Web Hosting)**

**Tabela `usuarios`** (Gestão de Contas e Assinaturas):

* `id` (BIGINT AUTO\_INCREMENT PRIMARY KEY), `nome` (VARCHAR), `email` (VARCHAR UNIQUE), `senha_hash` (VARCHAR), `status_plano` (ENUM('GRATUITO', 'PRO\_ATIVO', 'EXPIRADO')), `plano_expira_em` (DATETIME NULL), `criado_em` (TIMESTAMP), `atualizado_em` (TIMESTAMP).

**Tabela `zonas_risco_usuario_sinc`** (Sincronização de Áreas de Risco do Usuário):

* `id` (BIGINT AUTO\_INCREMENT PRIMARY KEY), `usuario_id` (BIGINT FK), `uuid_zona_local` (VARCHAR), `termo_ou_nome` (VARCHAR), `texto_normalizado` (VARCHAR), `tipo_correspondencia` (VARCHAR), `nivel_risco` (TINYINT), `cidade_uf` (VARCHAR), `ativo` (BOOLEAN), `atualizado_em` (TIMESTAMP) — mantém paridade bidirecional com a base SQLite local do dispositivo.

**Tabela `configuracoes_veiculo_sinc`** (Sincronização de Parâmetros de Consumo e Metas):

* `id` (BIGINT AUTO\_INCREMENT PRIMARY KEY), `usuario_id` (BIGINT FK), `preco_combustivel_centavos` (INT), `consumo_km_por_litro` (DECIMAL(5,2)), `minimo_liquido_por_km_centavos` (INT), `minimo_liquido_por_hora_centavos` (INT), `atualizado_em` (TIMESTAMP).

**Tabela `relatos_risco_comunidade`** (Base Colaborativa Curada):

* `id` (BIGINT AUTO\_INCREMENT PRIMARY KEY), `cidade_uf` (VARCHAR), `bairro_ou_rua` (VARCHAR), `texto_normalizado` (VARCHAR), `total_relatos` (INT DEFAULT 1), `status_verificacao` (ENUM('PENDENTE', 'VERIFICADO', 'REJEITADO')), `atualizado_em` (TIMESTAMP).

# **4\. Conformidade Legal, Licença e Distribuição Comercial**

## **4.1. Licença Open Source (MIT)**

* A arquitetura incorpora componentes do projeto GigFlow, licenciado sob a **MIT License** (Copyright (c) 2026 Emre Karaaslan).  
* Os termos da licença conferem direitos irrestritos de modificação, distribuição e exploração comercial do software, condicionando a utilização à manutenção do aviso original de direitos autorais e do termo MIT na documentação técnica e na tela de licenças de terceiros do aplicativo.

## **4.2. Diretrizes de Marca e Lojas (Play Store / App Store)**

* **Independência de Marca:** O Rota Segura não possui afiliação, vínculo societário ou suporte direto das operadoras Uber, 99 ou GO. Toda menção aos termos de terceiros atua sob estrita finalidade de interoperabilidade técnica.  
* **Remoção do Auto-Updater Original:** Os serviços legados de checagem remota apontando para o repositório original (`api.github.com/repos/w0wzahh/GigFlow`) devem ser descontinuados, concentrando as atualizações exclusivamente nos canais oficiais de distribuição e nas lojas oficiais mantidas pela Kias Tech.  
* **Justificativa da API de Acessibilidade (Play Store):** A permissão `AccessibilityService` deve ser explicitamente declarada como recurso assistivo e de proteção veicular, eliminando distrações operacionais ao evitar que o condutor faça cálculos matemáticos complexos ou leia fontes reduzidas em movimento.  
* **Privacidade e LGPD:** A leitura e inspeção de tela (via `AccessibilityService` no Android ou OCR no iOS) ocorre 100% localmente no dispositivo (*on-device*); o texto bruto das telas dos aplicativos de corrida (Uber, 99 e GO) nunca é transmitido a servidores externos. Apenas os dados cadastrais do motorista, status de assinatura, preferências de veículo e listas de zonas de risco cadastradas são sincronizados de forma criptografada via HTTPS com o banco MySQL na Hostinger, garantindo conformidade rigorosa com a LGPD e as políticas das lojas de aplicativos.

