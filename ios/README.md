# Rota Segura — Módulo iOS (Swift / SwiftUI)

Implementação nativa Apple iOS 16+ compatível com as restrições de *sandbox* da App Store:

- **RotaSeguraCore (Swift Package):** `NormalizadorTexto.swift`, `AnalisadorOferta.swift`, `MotorRegras.swift`, `ModelosRota.swift`, `IdiomaApp.swift` — com paridade exata de regras com o Android.
- **OCR On-Device (`LeitorTelaVision.swift`):** Leitura local via `Vision` (`VNRecognizeTextRequest`), sem enviar conteúdo bruto de tela para servidores.
- **Atalhos & Back Tap (`AtalhoAnaliseIntent.swift`):** Integração nativa com Apple Shortcuts e Toque Atrás (Ajustes → Acessibilidade → Toque → Tocar Atrás).
- **Cercas Virtuais (`GerenciadorCercasRisco.swift`):** Monitoramento via `CoreLocation` (`CLCircularRegion`) para alertas sonoros de proximidade.
- **SQLite3 Local + Login/Sync (`BancoLocalSQLite.swift`, `SessaoUsuario.swift`, `ClienteApiRotaSegura.swift`):** Fluxo completo de entrada (Login / Cadastro / Modo Offline), Onboarding, Sincronização Laravel Sanctum, Encerramento de Turno e Logout.

## Como gerar e abrir no Xcode (macOS)

```bash
cd ios
xcodegen generate
open RotaSegura.xcodeproj
```

Ou rodar os testes unitários do núcleo Swift:

```bash
cd ios
swift test
```
