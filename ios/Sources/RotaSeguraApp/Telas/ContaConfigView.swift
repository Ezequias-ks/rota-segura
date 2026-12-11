import SwiftUI
import RotaSeguraCore

public struct ContaConfigView: View {
    @ObservedObject var sessao: SessaoUsuario
    @ObservedObject var cercas: GerenciadorCercasRisco
    let banco: BancoLocalSQLite

    @State private var precoCombustivel = "5,89"
    @State private var consumoKmL = "10,0"
    @State private var metaKm = "1,80"
    @State private var metaHora = "30,00"
    @State private var idiomaSelecionado = IdiomaApp.idiomaAtual
    @State private var mensagemFeedback: String?
    @State private var confirmarLogout = false

    public var body: some View {
        NavigationStack {
            Form {
                Section(IdiomaApp.texto("Conta e Plano", "Cuenta y Plan", "Account & Plan")) {
                    if sessao.estado == .autenticado {
                        LabeledContent(IdiomaApp.texto("Motorista", "Conductor", "Driver"), value: sessao.nome)
                        LabeledContent("E-mail", value: sessao.email)
                        LabeledContent(IdiomaApp.texto("Plano", "Plan", "Plan"), value: sessao.statusPlano)

                        Button(IdiomaApp.texto("Sincronizar com a nuvem agora", "Sincronizar ahora", "Sync with cloud now")) {
                            Task { await sincronizarAgora() }
                        }
                    } else {
                        Text(IdiomaApp.texto("Modo Offline ativo", "Modo Offline activo", "Offline Mode active"))
                        Button(IdiomaApp.texto("Entrar ou criar conta", "Iniciar sesión o registrarse", "Sign in or register")) {
                            sessao.encerrarSessao()
                        }
                    }
                }

                Section(IdiomaApp.texto("Veículo e Combustível", "Vehículo y Combustible", "Vehicle & Fuel")) {
                    HStack {
                        Text(IdiomaApp.texto("Combustível (R$/L)", "Combustible (/L)", "Fuel (/L)"))
                        Spacer()
                        TextField("5,89", text: $precoCombustivel).multilineTextAlignment(.trailing).keyboardType(.decimalPad)
                    }
                    HStack {
                        Text(IdiomaApp.texto("Consumo médio (km/L)", "Consumo (km/L)", "Fuel economy (km/L)"))
                        Spacer()
                        TextField("10,0", text: $consumoKmL).multilineTextAlignment(.trailing).keyboardType(.decimalPad)
                    }
                    HStack {
                        Text(IdiomaApp.texto("Meta líquida (R$/km)", "Meta neta (/km)", "Net target (/km)"))
                        Spacer()
                        TextField("1,80", text: $metaKm).multilineTextAlignment(.trailing).keyboardType(.decimalPad)
                    }
                    HStack {
                        Text(IdiomaApp.texto("Meta líquida (R$/h)", "Meta neta (/h)", "Net target (/hr)"))
                        Spacer()
                        TextField("30,00", text: $metaHora).multilineTextAlignment(.trailing).keyboardType(.decimalPad)
                    }
                    Button(IdiomaApp.texto("Salvar parâmetros do veículo", "Guardar parámetros", "Save vehicle parameters")) {
                        salvarVeiculo()
                    }
                }

                Section(IdiomaApp.texto("Preferências", "Preferencias", "Preferences")) {
                    Picker(IdiomaApp.texto("Idioma", "Idioma", "Language"), selection: $idiomaSelecionado) {
                        ForEach(IdiomaSuportado.allCases, id: \.self) { idioma in
                            Text(idioma.nomeExibicao).tag(idioma)
                        }
                    }
                    .onChange(of: idiomaSelecionado) { novo in
                        IdiomaApp.definir(novo.rawValue)
                    }
                }

                Section(IdiomaApp.texto("Saída e Sessão", "Salida y Sesión", "Exit & Session")) {
                    Button(IdiomaApp.texto("Encerrar turno e pausar cercas", "Finalizar turno", "End shift & pause geofences")) {
                        cercas.pararTudo()
                        sessao.turnoAtivo = false
                        mensagemFeedback = IdiomaApp.texto("Turno encerrado.", "Turno finalizado.", "Shift ended.")
                    }

                    if sessao.estado == .autenticado {
                        Button(role: .destructive) {
                            confirmarLogout = true
                        } label: {
                            Text(IdiomaApp.texto("Sair da conta (Logout)", "Cerrar sesión", "Sign out"))
                        }
                    }
                }

                if let mensagemFeedback {
                    Section {
                        Text(mensagemFeedback).font(.footnote).foregroundStyle(.secondary)
                    }
                }
            }
            .navigationTitle(IdiomaApp.texto("Conta & Config", "Cuenta y Config", "Account"))
            .onAppear { carregarVeiculo() }
            .confirmationDialog(
                IdiomaApp.texto("Sair da conta", "Cerrar sesión", "Sign out"),
                isPresented: $confirmarLogout,
                titleVisibility: .visible
            ) {
                Button(IdiomaApp.texto("Sair e manter dados locais", "Salir y mantener datos", "Sign out & keep local data")) {
                    Task { await executarLogout(limparDados: false) }
                }
                Button(IdiomaApp.texto("Sair e limpar dados do iPhone", "Salir y borrar datos", "Sign out & wipe data"), role: .destructive) {
                    Task { await executarLogout(limparDados: true) }
                }
                Button(IdiomaApp.texto("Cancelar", "Cancelar", "Cancel"), role: .cancel) {}
            }
        }
    }

    private func carregarVeiculo() {
        let cfg = banco.obterConfiguracaoVeiculo()
        precoCombustivel = String(format: "%.2f", Double(cfg.precoCombustivelCentavos) / 100.0).replacingOccurrences(of: ".", with: ",")
        consumoKmL = String(format: "%.1f", cfg.consumoKmPorLitro).replacingOccurrences(of: ".", with: ",")
        metaKm = String(format: "%.2f", Double(cfg.minimoLiquidoPorKmCentavos) / 100.0).replacingOccurrences(of: ".", with: ",")
        metaHora = String(format: "%.2f", Double(cfg.minimoLiquidoPorHoraCentavos) / 100.0).replacingOccurrences(of: ".", with: ",")
    }

    private func salvarVeiculo() {
        func parse(_ texto: String) -> Double? {
            Double(texto.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: ",", with: "."))
        }
        guard let preco = parse(precoCombustivel),
              let consumo = parse(consumoKmL), consumo >= 1.0,
              let km = parse(metaKm),
              let hora = parse(metaHora) else {
            mensagemFeedback = IdiomaApp.texto("Verifique os valores numéricos.", "Verifica los números.", "Invalid numeric values.")
            return
        }
        banco.salvarConfiguracaoVeiculo(ConfiguracaoCombustivelVeiculo(
            precoCombustivelCentavos: Int((preco * 100).rounded()),
            consumoKmPorLitro: consumo,
            minimoLiquidoPorKmCentavos: Int((km * 100).rounded()),
            minimoLiquidoPorHoraCentavos: Int((hora * 100).rounded())
        ))
        mensagemFeedback = IdiomaApp.texto("Parâmetros salvos no SQLite local.", "Guardado en SQLite local.", "Saved locally.")
    }

    @MainActor
    private func sincronizarAgora() async {
        do {
            try await ClienteApiRotaSegura.sincronizar(urlBase: sessao.urlBaseApi, token: sessao.tokenBearer, banco: banco)
            carregarVeiculo()
            mensagemFeedback = IdiomaApp.texto("Sincronização concluída!", "¡Sincronización completa!", "Sync complete!")
        } catch {
            mensagemFeedback = error.localizedDescription
        }
    }

    @MainActor
    private func executarLogout(limparDados: Bool) async {
        cercas.pararTudo()
        await ClienteApiRotaSegura.sair(urlBase: sessao.urlBaseApi, token: sessao.tokenBearer)
        if limparDados {
            banco.limparDadosUsuario()
        }
        sessao.encerrarSessao(limparOnboarding: limparDados)
    }
}
