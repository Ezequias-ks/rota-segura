import SwiftUI
import RotaSeguraCore

public struct TelaAutenticacaoView: View {
    @ObservedObject var sessao: SessaoUsuario
    let banco: BancoLocalSQLite

    @State private var modoCadastro = false
    @State private var nome = ""
    @State private var cidadeUf = ""
    @State private var email = ""
    @State private var senha = ""
    @State private var urlApi = ""
    @State private var mostrarConfigServidor = false
    @State private var carregando = false
    @State private var mensagemErro: String?

    public var body: some View {
        NavigationStack {
            Form {
                Section {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Kias Tech · Rota Segura")
                            .font(.caption.bold())
                            .foregroundStyle(.blue)
                        Text(IdiomaApp.texto("Bem-vindo ao Rota Segura", "Bienvenido a Rota Segura", "Welcome to Rota Segura"))
                            .font(.title2.bold())
                        Text(IdiomaApp.texto(
                            "Entre para sincronizar áreas de risco e veículo, ou continue no modo offline.",
                            "Inicia sesión para sincronizar zonas de riesgo y vehículo, o continúa sin conexión.",
                            "Sign in to sync risk zones and vehicle settings, or continue offline."
                        ))
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 6)

                    Picker("", selection: $modoCadastro) {
                        Text(IdiomaApp.texto("Entrar", "Iniciar sesión", "Sign in")).tag(false)
                        Text(IdiomaApp.texto("Criar conta", "Crear cuenta", "Create account")).tag(true)
                    }
                    .pickerStyle(.segmented)
                }

                Section {
                    if modoCadastro {
                        TextField(IdiomaApp.texto("Nome completo", "Nombre completo", "Full name"), text: $nome)
                        TextField(IdiomaApp.texto("Cidade/UF (ex.: Salvador/BA)", "Ciudad", "City/State"), text: $cidadeUf)
                    }
                    TextField(IdiomaApp.texto("E-mail", "Correo electrónico", "Email"), text: $email)
                        .keyboardType(.emailAddress)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                    SecureField(IdiomaApp.texto("Senha (mín. 6 caracteres)", "Contraseña", "Password"), text: $senha)
                }

                if let mensagemErro {
                    Section {
                        Text(mensagemErro)
                            .foregroundStyle(.red)
                            .font(.footnote)
                    }
                }

                Section {
                    Button {
                        Task { await enviar() }
                    } label: {
                        HStack {
                            Spacer()
                            if carregando {
                                ProgressView()
                            } else {
                                Text(modoCadastro
                                     ? IdiomaApp.texto("Criar conta e entrar", "Crear cuenta y entrar", "Create account")
                                     : IdiomaApp.texto("Entrar no aplicativo", "Entrar", "Sign in"))
                                .bold()
                            }
                            Spacer()
                        }
                    }
                    .disabled(carregando)

                    Button(IdiomaApp.texto("Continuar sem conta (Modo Offline)", "Continuar sin cuenta (Offline)", "Continue offline")) {
                        sessao.entrarModoOffline()
                    }
                    .foregroundStyle(.secondary)
                }

                Section {
                    DisclosureGroup(IdiomaApp.texto("Servidor da API", "Servidor API", "API Server"), isExpanded: $mostrarConfigServidor) {
                        TextField("https://api.rotasegura.kiastech.com.br", text: $urlApi)
                            .textInputAutocapitalization(.never)
                            .autocorrectionDisabled()
                    }
                } footer: {
                    Text(IdiomaApp.texto(
                        "LGPD: toda análise de tela via Apple Vision ocorre 100% no seu iPhone.",
                        "Privacidad: el OCR con Apple Vision ocurre 100% en tu iPhone.",
                        "Privacy: Apple Vision OCR runs 100% on your iPhone."
                    ))
                }
            }
            .onAppear { urlApi = sessao.urlBaseApi }
        }
    }

    @MainActor
    private func enviar() async {
        mensagemErro = nil
        carregando = true
        defer { carregando = false }

        do {
            let base = urlApi.isEmpty ? sessao.urlBaseApi : urlApi
            let (token, usuario): (String, [String: Any]) = if modoCadastro {
                try await ClienteApiRotaSegura.cadastrar(urlBase: base, nome: nome, email: email, senha: senha, cidadeUf: cidadeUf)
            } else {
                try await ClienteApiRotaSegura.entrar(urlBase: base, email: email, senha: senha)
            }
            sessao.registrarLogin(token: token, usuario: usuario, urlBase: base)
            try? await ClienteApiRotaSegura.sincronizar(urlBase: base, token: token, banco: banco)
        } catch {
            mensagemErro = error.localizedDescription
        }
    }
}
