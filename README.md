<div align="center">

# Rota Segura

**Viabilidade financeira e proteção de rota em tempo real para motoristas de aplicativo.**

Assistente inteligente multiplataforma (**Android** e **iOS**) para motoristas da **Uber**, **99** e **GO**. Analisa chamadas em tempo real, calcula o lucro líquido descontando o custo real de combustível (origem + destino) e alerta imediatamente sobre bairros, ruas e áreas de risco cadastradas pelo próprio motorista.

[![Plataformas](https://img.shields.io/badge/Plataformas-Android%208.0%2B%20%7C%20iOS%2016%2B-3DDC84)](#arquitetura-multiplataforma)
[![Backend](https://img.shields.io/badge/Backend-Laravel%2013.x%20%7C%20PHP%208.4%20%7C%20MySQL-FF2D20)](#backend-e-sincronização-em-nuvem-hostinger)
[![Licença](https://img.shields.io/badge/Licença-MIT-blue.svg)](LICENSE)
[![Internacionalização](https://img.shields.io/badge/i18n-PT--BR%20%7C%20EN%20%7C%20ES-orange)](#internacionalização-i18n)

</div>

---

## Visão Geral

O **Rota Segura** é um produto desenvolvido pela **Kias Tech** com o objetivo de dar ao motorista profissional controle total sobre duas variáveis críticas antes de aceitar qualquer viagem: **rentabilidade líquida** e **segurança pessoal**.

Diferente de calculadoras simples que olham apenas o valor bruto da corrida, o sistema considera a distância de deslocamento até o embarque, o trajeto até o destino, o gasto exato com combustível do veículo e uma lista personalizável de zonas e logradouros a evitar.

> **Aviso de Independência:** O Rota Segura é um produto independente e não possui vínculo, patrocínio ou endosso da Uber, 99, GO ou qualquer outra plataforma. Os nomes das plataformas são utilizados exclusivamente para indicar compatibilidade operacional.

---

## Funcionalidades Principais

* **Cálculo Completo de Viabilidade (Origem + Destino + Combustível):**
  * Lê o valor ofertado, distância até o passageiro, distância da viagem e tempo estimado.
  * Desconta automaticamente o custo do combustível com base no consumo médio do veículo (`km/L`) e valor pago no abastecimento (`R$/L`).
  * Exibe o ganho líquido real (`R$/km` e `R$/h`) em um semáforo visual intuitivo (**Verde**, **Amarelo** ou **Vermelho**).
* **Alerta Inteligente de Áreas de Risco (Blacklist Personalizada):**
  * Permite ao motorista cadastrar palavras-chave, nomes de ruas, avenidas, bairros, comunidades ou regiões que deseja evitar.
  * Normalização instantânea de texto (ignora acentos e caixa alta/baixa) para resposta em menos de `10 ms`.
  * **Prioridade de Segurança:** Se o embarque ou destino coincidir com uma zona de risco cadastrada, o card flutuante exibe alerta crítico vermelho e sinal sonoro/vibratório, independentemente de o valor da corrida ser alto.
* **Regras Individuais por Aplicativo:**
  * Configurações independentes para **Uber**, **99** e **GO**.
* **Arquitetura Offline-First com Sincronização em Nuvem:**
  * Processamento de tela 100% local no dispositivo (o conteúdo bruto das telas nunca sai do aparelho) combinado com backup sincronizado de listas de risco, parâmetros do veículo e assinatura.

---

## Arquitetura Multiplataforma

### Android (Nativo — Kotlin)
* **Leitura de Tela (`AccessibilityService`):** Escopo restrito exclusivamente aos pacotes dos aplicativos de motorista configurados (`com.ubercab.driver`, `com.taxis99`, `com.app99.driver`, etc.).
* **Motor de Extração (`AnalisadorOferta.kt`, derivado de `OfferParser.kt`):** Baseado em expressões regulares (Regex) resilientes a mudanças menores de layout, preparado para padrões brasileiros (`R$`, `km`, `m`, `min`, logradouros) e expansível para outros idiomas.
* **Sobreposição Visual (`WindowManager` Overlay):** Card flutuante leve que não bloqueia o toque nos botões nativos do aplicativo de corrida.
* **Persistência Local (`SQLite`):** Armazenamento local para leitura e validação instantânea sem depender de conexão de internet.

### iOS (Swift / Apple Ecosystem)
* **Captura Assistida + OCR On-Device (`Apple Vision`):** Acionamento via *Back Tap* (Toque Atrás) ou Atalhos do iOS para leitura local da tela sem violar o sandbox do sistema, disparando banner de notificação imediato com o veredito financeiro e de risco.
* **Cercas Virtuais (`CoreLocation` Geofencing):** Monitoramento de turno e alertas sonoros preventivos ao se aproximar de perímetros restritos cadastrados.

### Backend e Sincronização em Nuvem (Hostinger)
* **Stack Oficial:** API REST e Painel Administrativo desenvolvidos em **Laravel 13.x** (**PHP 8.4**) com banco de dados **MySQL** gerenciado na hospedagem **Hostinger (Premium Web Hosting)**.
* **Autenticação:** Tokens Bearer leves via **Laravel Sanctum** para comunicação segura (HTTPS) com os aplicativos Android e iOS, e sessões web para o Painel Administrativo da Kias Tech.
* **Papel da Nuvem:** Gerenciamento de contas, controle de planos/assinaturas comerciais, backup bidirecional das listas de áreas de risco e configurações do veículo, além de suporte a base colaborativa moderada de alertas regionais.

---

## Internacionalização (i18n)

Embora lançado inicialmente com foco no mercado brasileiro (`pt-BR`, `BRL / R$`, `km`), toda a camada de formatação monetária e parsing de unidades foi projetada para suportar expansão global:
* **Moedas:** Real (`R$`), Dólar (`$`), Euro (`€`), Peso (`$`), entre outras (valores armazenados internamente em centavos inteiros).
* **Unidades:** Quilômetros (`km`) e Milhas (`mi`).
* **Idiomas:** Português, Inglês e Espanhol.

---

## Estrutura do Projeto

```text
rota-segura/
├── android/                 # Aplicativo nativo Android (Kotlin, SQLite, AccessibilityService)
│   └── app/src/main/
│       ├── java/.../        # Parser de ofertas, motor de regras de risco, overlay, UI
│       └── res/             # Configurações de acessibilidade, strings i18n, layouts
├── ios/                     # Módulo iOS (Swift, Vision OCR, CoreLocation Geofencing)
├── backend/                 # API REST e Painel Admin em Laravel 13.x (PHP 8.4 + MySQL)
├── docs/                    # Documentação técnica, planejamento e log de processo (gemini-process.md)
├── LICENSE                  # Licença MIT (mantendo atribuição ao núcleo base GigFlow)
└── README.md
```

---

## Status Atual do Projeto

- **Concluído (Versão Completa Multiplataforma):**
  - **Android (`android/`):** Núcleo Offline-First (`NormalizadorTexto.kt`, `BancoLocal.kt` v2, `AnalisadorOferta.kt`, `MotorRegras.kt`, `ControladorSobreposicao.kt`), suporte multi-idioma (`pt-BR`, `es-ES`, `en-US`), fluxo completo de entrada e saída (`TelaAutenticacao.kt` Login/Cadastro/Modo Offline, `TelaBoasVindas.kt` Onboarding, `SessaoUsuario.kt`, `ClienteApiRotaSegura.kt` sincronização bidirecional + alertas comunitários, encerramento de turno operacional e logout seguro), testes unitários JUnit e CI em `.github/workflows/android-apk.yml`.
  - **Backend REST & Painel Admin (`backend/`):** API Laravel 13.x (PHP 8.4 + MySQL Hostinger) com autenticação Sanctum (`cadastro`, `login`, `logout`, `perfil`, `excluir conta`), sincronização bidirecional (`GET/POST /api/v1/sincronizacao`), relatos comunitários (`/api/v1/comunidade/relatos`), comando agendado `rotasegura:expirar-planos`, Painel Administrativo Web Kias Tech (`/admin`), testes Feature e CI em `.github/workflows/backend-tests.yml`.
  - **iOS (`ios/`):** Pacote `RotaSeguraCore` (Swift 5.9 com paridade exata de regras e testes `XCTest` + CI em `.github/workflows/ios-swift-tests.yml`) e app SwiftUI (`RotaSeguraApp`) com Login/Cadastro/Offline, Onboarding, OCR local via *Apple Vision* (`LeitorTelaVision.swift`), Atalhos/*Back Tap* (`AtalhoAnaliseIntent.swift`), Geofencing (`GerenciadorCercasRisco.swift`), SQLite3 local e Logout seguro.
  - **Documentação e Conformidade (`docs/`):** Política LGPD e declaração para lojas em [docs/conformidade-lojas-lgpd.md](docs/conformidade-lojas-lgpd.md) e guia de execução manual em [docs/minhas-tarefas-passo-a-passo.md](docs/minhas-tarefas-passo-a-passo.md).
- **Próximas ações manuais do responsável:** Seguir o passo a passo em [docs/minhas-tarefas-passo-a-passo.md](docs/minhas-tarefas-passo-a-passo.md) (subir `backend/` na Hostinger, descobrir o `packageName` oficial do app GO, testar o fluxo completo no aparelho e assinar para as lojas).
- **Acompanhamento:** Consulte [docs/gemini-process.md](docs/gemini-process.md) para o histórico detalhado de decisões e entregas.