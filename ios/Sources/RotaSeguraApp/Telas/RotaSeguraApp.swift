import SwiftUI
import RotaSeguraCore

@main
public struct RotaSeguraApp: App {
    @StateObject private var sessao = SessaoUsuario()
    @StateObject private var cercas = GerenciadorCercasRisco()
    private let banco = BancoLocalSQLite()

    public init() {}

    public var body: some Scene {
        WindowGroup {
            Group {
                if sessao.estado == .naoAutenticado {
                    TelaAutenticacaoView(sessao: sessao, banco: banco)
                } else {
                    FluxoPrincipalView(sessao: sessao, cercas: cercas, banco: banco)
                }
            }
            .onAppear {
                NotificadorRisco.solicitarPermissao()
            }
        }
    }
}

private struct FluxoPrincipalView: View {
    @ObservedObject var sessao: SessaoUsuario
    @ObservedObject var cercas: GerenciadorCercasRisco
    let banco: BancoLocalSQLite
    @State private var mostrarOnboarding = false

    var body: some View {
        TabView {
            PainelView(sessao: sessao, cercas: cercas, banco: banco)
                .tabItem {
                    Label(IdiomaApp.texto("Início", "Inicio", "Home"), systemImage: "house.fill")
                }

            ZonasRiscoView(banco: banco, cercas: cercas)
                .tabItem {
                    Label(IdiomaApp.texto("Áreas de Risco", "Zonas de Riesgo", "Risk Zones"), systemImage: "shield.lefthalf.filled")
                }

            ContaConfigView(sessao: sessao, cercas: cercas, banco: banco)
                .tabItem {
                    Label(IdiomaApp.texto("Conta & Config", "Cuenta y Config", "Account"), systemImage: "slider.horizontal.3")
                }
        }
        .onAppear {
            if !sessao.onboardingConcluido {
                mostrarOnboarding = true
            }
            if sessao.estado == .autenticado {
                Task {
                    try? await ClienteApiRotaSegura.sincronizar(
                        urlBase: sessao.urlBaseApi,
                        token: sessao.tokenBearer,
                        banco: banco
                    )
                }
            }
        }
        .sheet(isPresented: $mostrarOnboarding) {
            TelaBoasVindasView(sessao: sessao, cercas: cercas)
        }
    }
}
