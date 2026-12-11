@extends('admin.layout')

@section('titulo', 'Visão Geral — Rota Segura Admin')

@section('conteudo')
    <div class="grid">
        <div class="card">
            <div class="metric-label">Motoristas</div>
            <div class="metric-val">{{ $metricas['total_usuarios'] }}</div>
        </div>
        <div class="card">
            <div class="metric-label">PRO Ativos</div>
            <div class="metric-val" style="color:#16a34a;">{{ $metricas['pro_ativos'] }}</div>
        </div>
        <div class="card">
            <div class="metric-label">Gratuitos / Expirados</div>
            <div class="metric-val">{{ $metricas['gratuitos'] }} / {{ $metricas['expirados'] }}</div>
        </div>
        <div class="card">
            <div class="metric-label">Zonas Sincronizadas</div>
            <div class="metric-val">{{ $metricas['zonas_sincronizadas'] }}</div>
        </div>
        <div class="card">
            <div class="metric-label">Relatos Pendentes</div>
            <div class="metric-val" style="color:#d97706;">{{ $metricas['relatos_pendentes'] }}</div>
        </div>
    </div>

    <div class="card">
        <h2 style="margin-top:0;">Relatos Comunitários Pendentes</h2>
        @if ($relatosPendentes->isEmpty())
            <p style="color:#64748b;">Nenhum relato aguardando moderação.</p>
        @else
            <table>
                <thead>
                    <tr>
                        <th>Cidade/UF</th>
                        <th>Local</th>
                        <th>Relatos</th>
                        <th>Ações</th>
                    </tr>
                </thead>
                <tbody>
                    @foreach ($relatosPendentes as $relato)
                        <tr>
                            <td>{{ $relato->cidade_uf }}</td>
                            <td>{{ $relato->bairro_ou_rua }}</td>
                            <td>{{ $relato->total_relatos }}</td>
                            <td>
                                <form class="inline" method="POST" action="{{ route('admin.relatos.moderar', $relato) }}">
                                    @csrf
                                    @method('PATCH')
                                    <button type="submit" name="status_verificacao" value="VERIFICADO" class="btn btn-success">Aprovar</button>
                                    <button type="submit" name="status_verificacao" value="REJEITADO" class="btn btn-danger">Rejeitar</button>
                                </form>
                            </td>
                        </tr>
                    @endforeach
                </tbody>
            </table>
        @endif
    </div>

    <div class="card">
        <h2 style="margin-top:0;">Últimos Motoristas Cadastrados</h2>
        <table>
            <thead>
                <tr>
                    <th>Nome</th>
                    <th>E-mail</th>
                    <th>Cidade/UF</th>
                    <th>Plano</th>
                    <th>Cadastro</th>
                </tr>
            </thead>
            <tbody>
                @forelse ($ultimosUsuarios as $u)
                    <tr>
                        <td>{{ $u->nome }}</td>
                        <td>{{ $u->email }}</td>
                        <td>{{ $u->cidade_uf_padrao ?: '—' }}</td>
                        <td>
                            <span class="badge {{ $u->status_plano === 'PRO_ATIVO' ? 'badge-green' : ($u->status_plano === 'EXPIRADO' ? 'badge-red' : 'badge-gray') }}">
                                {{ $u->status_plano }}
                            </span>
                        </td>
                        <td>{{ $u->criado_em?->format('d/m/Y H:i') }}</td>
                    </tr>
                @empty
                    <tr><td colspan="5" style="color:#64748b;">Nenhum motorista cadastrado ainda.</td></tr>
                @endforelse
            </tbody>
        </table>
    </div>
@endsection
