import SwiftUI
import PhotosUI
import RotaSeguraCore

public struct PainelView: View {
    @ObservedObject var sessao: SessaoUsuario
    @ObservedObject var cercas: GerenciadorCercasRisco
    let banco: BancoLocalSQLite

    @State private var itemFoto: PhotosPickerItem?
    @State private var ultimaAvaliacao: OfertaAvaliadaRota?
    @State private var mensagemStatus: String?

    public var body: some View {
        NavigationStack {
            List {
                Section {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(sessao.estado == .autenticado ? sessao.nome : IdiomaApp.texto("Modo Offline", "Modo Offline", "Offline Mode"))
                                .font(.headline)
                            Text(sessao.estado == .autenticado ? "\(sessao.statusPlano) · \(sessao.cidadeUfPadrao)" : IdiomaApp.texto("Dados salvos apenas neste iPhone", "Datos solo en este iPhone", "Saved on-device only"))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Button(sessao.turnoAtivo ? IdiomaApp.texto("Encerrar Turno", "Finalizar Turno", "End Shift") : IdiomaApp.texto("Iniciar Turno", "Iniciar Turno", "Start Shift")) {
                            alternarTurno()
                        }
                        .buttonStyle(.borderedProminent)
                        .tint(sessao.turnoAtivo ? .red : .green)
                    }
                }

                Section(IdiomaApp.texto("Análise Assistida (Apple Vision OCR)", "Análisis Asistido (Apple Vision)", "Assisted OCR Analysis")) {
                    PhotosPicker(selection: $itemFoto, matching: .screenshots) {
                        Label(IdiomaApp.texto("Analisar captura de tela de corrida", "Analizar captura de pantalla", "Analyze ride screenshot"), systemImage: "camera.viewfinder")
                    }

                    Button {
                        simularOfertaTeste(comRisco: false)
                    } label: {
                        Label(IdiomaApp.texto("Simular oferta lucrativa (R$ 26,50)", "Simular oferta rentable", "Simulate good offer"), systemImage: "bolt.fill")
                    }

                    Button(role: .destructive) {
                        simularOfertaTeste(comRisco: true)
                    } label: {
                        Label(IdiomaApp.texto("Simular alerta de área de risco", "Simular alerta de riesgo", "Simulate risk zone alert"), systemImage: "exclamationmark.triangle.fill")
                    }
                }

                if let avaliada = ultimaAvaliacao {
                    Section(IdiomaApp.texto("Último Veredito", "Último Veredicto", "Last Verdict")) {
                        VStack(alignment: .leading, spacing: 6) {
                            Text(avaliada.temRiscoCritico
                                 ? IdiomaApp.texto("ÁREA DE RISCO CRÍTICA", "ZONA DE RIESGO CRÍTICA", "CRITICAL RISK ZONE")
                                 : avaliada.veredito.rawValue)
                            .font(.headline)
                            .foregroundStyle(avaliada.veredito == .verde ? .green : (avaliada.veredito == .amarelo ? .orange : .red))

                            Text("\(IdiomaApp.texto("Líquido", "Neto", "Net")): \(NotificadorRisco.formatarCentavos(avaliada.lucroLiquidoCentavos, moeda: avaliada.oferta.simboloMoeda)) · \(IdiomaApp.texto("Combustível", "Combustible", "Fuel")): -\(NotificadorRisco.formatarCentavos(avaliada.custoCombustivelCentavos, moeda: avaliada.oferta.simboloMoeda))")
                                .font(.subheadline)

                            if !avaliada.motivos.isEmpty {
                                Text(avaliada.motivos.joined(separator: " · "))
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                        }
                    }
                }

                if let mensagemStatus {
                    Section {
                        Text(mensagemStatus).font(.footnote).foregroundStyle(.secondary)
                    }
                }
            }
            .navigationTitle("Rota Segura")
            .onChange(of: itemFoto) { novoItem in
                guard let novoItem else { return }
                Task { await analisarCaptura(item: novoItem) }
            }
        }
    }

    private func alternarTurno() {
        if sessao.turnoAtivo {
            cercas.pararTudo()
            sessao.turnoAtivo = false
            mensagemStatus = IdiomaApp.texto("Turno encerrado e cercas virtuais pausadas.", "Turno finalizado.", "Shift ended.")
        } else {
            cercas.solicitarPermissao()
            cercas.atualizarCercas(zonas: banco.listarZonasRisco(apenasAtivas: true))
            sessao.turnoAtivo = true
            mensagemStatus = IdiomaApp.texto("Turno ativo: monitoramento de cercas de risco habilitado.", "Turno activo.", "Shift active.")
        }
    }

    private func simularOfertaTeste(comRisco: Bool) {
        let config = banco.obterConfiguracaoVeiculo()
        var zonas = banco.listarZonasRisco(apenasAtivas: true)
        let endereco = if comRisco {
            zonas.first?.termoOuNome ?? {
                let z = ZonaRisco(termoOuNome: "Área de Risco Simulada", nivelRisco: .evitarCritico)
                zonas.append(z)
                return z.termoOuNome
            }()
        } else {
            "Av. Paralela, 1400 - Centro"
        }

        let oferta = OfertaDetectada(
            valorBrutoCentavos: 2650,
            distanciaEmbarqueKm: 2.1,
            distanciaTrajetoKm: 8.4,
            distanciaTotalKm: 10.5,
            duracaoMinutos: 22,
            textosBrutos: ["R$ 26,50", "2,1 km até você", "8,4 km", "22 min", endereco],
            enderecosDetectados: [endereco]
        )
        let avaliada = MotorRegras.avaliar(oferta: oferta, parametros: ParametrosAvaliacao(configVeiculo: config), zonasAtivas: zonas)
        ultimaAvaliacao = avaliada
        NotificadorRisco.exibirVeredito(avaliada)
    }

    @MainActor
    private func analisarCaptura(item: PhotosPickerItem) async {
        do {
            guard let data = try await item.loadTransferable(type: Data.self),
                  let imagem = UIImage(data: data) else { return }
            let linhas = try await LeitorTelaVision.extrairLinhas(daImagem: imagem)
            guard let oferta = AnalisadorOferta.analisar(linhasOCR: linhas) else {
                mensagemStatus = IdiomaApp.texto("Nenhuma oferta reconhecida nesta imagem.", "No se reconoció ninguna oferta.", "No valid offer detected.")
                return
            }
            let config = banco.obterConfiguracaoVeiculo()
            let zonas = banco.listarZonasRisco(apenasAtivas: true)
            let avaliada = MotorRegras.avaliar(oferta: oferta, parametros: ParametrosAvaliacao(configVeiculo: config), zonasAtivas: zonas)
            ultimaAvaliacao = avaliada
            NotificadorRisco.exibirVeredito(avaliada)
        } catch {
            mensagemStatus = error.localizedDescription
        }
    }
}
