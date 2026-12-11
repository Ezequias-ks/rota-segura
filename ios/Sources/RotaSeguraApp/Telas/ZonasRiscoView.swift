import SwiftUI
import RotaSeguraCore

public struct ZonasRiscoView: View {
    let banco: BancoLocalSQLite
    @ObservedObject var cercas: GerenciadorCercasRisco

    @State private var zonas: [ZonaRisco] = []
    @State private var mostrarNovaZona = false
    @State private var termo = ""
    @State private var cidadeUf = ""
    @State private var tipo: TipoCorrespondencia = .palavraChave
    @State private var nivel: NivelRisco = .evitarCritico
    @State private var latTexto = ""
    @State private var lonTexto = ""

    public var body: some View {
        NavigationStack {
            List {
                if zonas.isEmpty {
                    Text(IdiomaApp.texto(
                        "Nenhuma área de risco cadastrada. Toque em + para adicionar ruas ou bairros.",
                        "No hay zonas de riesgo. Toca + para añadir calles o barrios.",
                        "No risk zones saved. Tap + to add streets or neighborhoods."
                    ))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                } else {
                    ForEach(zonas) { zona in
                        HStack {
                            Image(systemName: zona.nivelRisco == .evitarCritico ? "exclamationmark.octagon.fill" : "exclamationmark.triangle.fill")
                                .foregroundStyle(zona.ativo ? (zona.nivelRisco == .evitarCritico ? .red : .orange) : .gray)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(zona.termoOuNome).font(.body.weight(.medium))
                                Text("\(zona.nivelRisco.rotulo) · \(zona.tipoCorrespondencia.rotulo)")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer()
                            Toggle("", isOn: Binding(
                                get: { zona.ativo },
                                set: { novo in
                                    banco.alternarAtivoZonaRisco(id: zona.id, ativo: novo)
                                    recarregar()
                                }
                            ))
                            .labelsHidden()
                        }
                        .swipeActions {
                            Button(role: .destructive) {
                                banco.excluirZonaRisco(id: zona.id)
                                recarregar()
                            } label: {
                                Label(IdiomaApp.texto("Excluir", "Eliminar", "Delete"), systemImage: "trash")
                            }
                        }
                    }
                }
            }
            .navigationTitle(IdiomaApp.texto("Áreas de Risco", "Zonas de Riesgo", "Risk Zones"))
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button {
                        mostrarNovaZona = true
                    } label: {
                        Image(systemName: "plus")
                    }
                }
            }
            .onAppear { recarregar() }
            .sheet(isPresented: $mostrarNovaZona) {
                NavigationStack {
                    Form {
                        Section {
                            TextField(IdiomaApp.texto("Rua, bairro ou palavra-chave", "Calle, barrio o palabra clave", "Street, neighborhood or keyword"), text: $termo)
                            TextField(IdiomaApp.texto("Cidade/UF (opcional)", "Ciudad (opcional)", "City/State (optional)"), text: $cidadeUf)
                            Picker(IdiomaApp.texto("Correspondência", "Coincidencia", "Match"), selection: $tipo) {
                                ForEach(TipoCorrespondencia.allCases, id: \.self) { t in
                                    Text(t.rotulo).tag(t)
                                }
                            }
                            Picker(IdiomaApp.texto("Nível", "Nivel", "Level"), selection: $nivel) {
                                ForEach(NivelRisco.allCases, id: \.self) { n in
                                    Text(n.rotulo).tag(n)
                                }
                            }
                        }
                        Section(IdiomaApp.texto("Cerca Virtual GPS (Opcional)", "Geocerca GPS (Opcional)", "GPS Geofence (Optional)")) {
                            TextField("Latitude (ex.: -12.9714)", text: $latTexto).keyboardType(.numbersAndPunctuation)
                            TextField("Longitude (ex.: -38.5014)", text: $lonTexto).keyboardType(.numbersAndPunctuation)
                        }
                    }
                    .navigationTitle(IdiomaApp.texto("Nova Área de Risco", "Nueva Zona", "New Risk Zone"))
                    .toolbar {
                        ToolbarItem(placement: .cancellationAction) {
                            Button(IdiomaApp.texto("Cancelar", "Cancelar", "Cancel")) { mostrarNovaZona = false }
                        }
                        ToolbarItem(placement: .confirmationAction) {
                            Button(IdiomaApp.texto("Salvar", "Guardar", "Save")) {
                                guard termo.trimmingCharacters(in: .whitespacesAndNewlines).count >= 3 else { return }
                                banco.inserirZonaRisco(
                                    termoOuNome: termo,
                                    tipoCorrespondencia: tipo,
                                    nivelRisco: nivel,
                                    cidadeUf: cidadeUf,
                                    latitude: Double(latTexto.replacingOccurrences(of: ",", with: ".")),
                                    longitude: Double(lonTexto.replacingOccurrences(of: ",", with: "."))
                                )
                                termo = ""
                                latTexto = ""
                                lonTexto = ""
                                mostrarNovaZona = false
                                recarregar()
                            }
                        }
                    }
                }
            }
        }
    }

    private func recarregar() {
        zonas = banco.listarZonasRisco(apenasAtivas: false)
        cercas.atualizarCercas(zonas: zonas)
    }
}
