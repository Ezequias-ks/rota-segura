import SwiftUI
import RotaSeguraCore

public struct TelaBoasVindasView: View {
    @ObservedObject var sessao: SessaoUsuario
    @ObservedObject var cercas: GerenciadorCercasRisco
    @Environment(\.dismiss) private var dismiss

    public var body: some View {
        NavigationStack {
            List {
                Section(IdiomaApp.texto("Como funciona no iPhone", "Cómo funciona en iPhone", "How it works on iPhone")) {
                    Label {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(IdiomaApp.texto("1. Atalho / Toque Atrás (Back Tap)", "1. Atajo / Toque Trasero", "1. Shortcuts / Back Tap"))
                                .font(.headline)
                            Text(IdiomaApp.texto(
                                "Em Ajustes → Acessibilidade → Toque → Tocar Atrás, vincule o atalho \"Analisar Corrida no Rota Segura\" para ler ofertas localmente com Apple Vision.",
                                "En Ajustes → Accesibilidad → Tocar → Toque posterior, vincula el atajo \"Analisar Corrida no Rota Segura\".",
                                "In Settings → Accessibility → Touch → Back Tap, link the Shortcut for instant on-device Vision OCR."
                            ))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                        }
                    } icon: {
                        Image(systemName: "hand.tap.fill").foregroundStyle(.blue)
                    }

                    Label {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(IdiomaApp.texto("2. Cercas Virtuais (Geofencing)", "2. Geocercas (Geofencing)", "2. Risk Geofencing"))
                                .font(.headline)
                            Text(IdiomaApp.texto(
                                "Permita localização contínua para receber alerta sonoro ao se aproximar de áreas de risco durante o turno.",
                                "Permite ubicación continua para recibir alerta al acercarte a zonas de riesgo.",
                                "Allow location access for proximity alerts near saved risk areas."
                            ))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                        }
                    } icon: {
                        Image(systemName: "location.fill").foregroundStyle(.orange)
                    }
                    .onTapGesture { cercas.solicitarPermissao() }

                    Label {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(IdiomaApp.texto("3. Combustível e Escudo", "3. Combustible y Escudo", "3. Fuel & Shield"))
                                .font(.headline)
                            Text(IdiomaApp.texto(
                                "Configure preço do combustível, km/L e seus bairros/ruas a evitar na aba Conta & Config.",
                                "Configura el combustible y tus zonas a evitar en Cuenta y Config.",
                                "Set fuel price, km/L and your risk shield in the Account tab."
                            ))
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                        }
                    } icon: {
                        Image(systemName: "shield.lefthalf.filled").foregroundStyle(.red)
                    }
                }

                Section {
                    Button {
                        sessao.concluirOnboarding()
                        dismiss()
                    } label: {
                        HStack {
                            Spacer()
                            Text(IdiomaApp.texto("Começar a dirigir com segurança", "Comenzar ahora", "Get started"))
                                .bold()
                            Spacer()
                        }
                    }
                }
            }
            .navigationTitle(IdiomaApp.texto("Boas-vindas", "Bienvenida", "Welcome"))
        }
    }
}
