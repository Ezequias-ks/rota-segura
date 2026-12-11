@extends('admin.layout')

@section('titulo', 'Motoristas e Planos — Rota Segura Admin')

@section('conteudo')
    <div class="card">
        <form method="GET" action="{{ route('admin.usuarios') }}" class="inline">
            <input type="text" name="busca" value="{{ $busca }}" placeholder="Nome, e-mail ou Cidade/UF">
            <select name="plano">
                <option value="">Todos os planos</option>
                <option value="GRATUITO" @selected($plano === 'GRATUITO')>GRATUITO</option>
                <option value="PRO_ATIVO" @selected($plano === 'PRO_ATIVO')>PRO_ATIVO</option>
                <option value="EXPIRADO" @selected($plano === 'EXPIRADO')>EXPIRADO</option>
            </select>
            <button type="submit" class="btn btn-primary">Filtrar</button>
        </form>
    </div>

    <div class="card">
        <table>
            <thead>
                <tr>
                    <th>Motorista</th>
                    <th>Cidade/UF</th>
                    <th>Zonas</th>
                    <th>Plano</th>
                    <th>Expira em</th>
                    <th>Atualizar Plano</th>
                </tr>
            </thead>
            <tbody>
                @forelse ($usuarios as $usuario)
                    <tr>
                        <td>
                            <strong>{{ $usuario->nome }}</strong><br>
                            <small style="color:#64748b;">{{ $usuario->email }}</small>
                        </td>
                        <td>{{ $usuario->cidade_uf_padrao ?: '—' }}</td>
                        <td>{{ $usuario->zonas_risco_count }}</td>
                        <td>
                            <span class="badge {{ $usuario->status_plano === 'PRO_ATIVO' ? 'badge-green' : ($usuario->status_plano === 'EXPIRADO' ? 'badge-red' : 'badge-gray') }}">
                                {{ $usuario->status_plano }}
                            </span>
                        </td>
                        <td>{{ $usuario->plano_expira_em?->format('d/m/Y') ?: '—' }}</td>
                        <td>
                            <form class="inline" method="POST" action="{{ route('admin.usuarios.plano', $usuario) }}">
                                @csrf
                                @method('PATCH')
                                <select name="status_plano">
                                    <option value="GRATUITO" @selected($usuario->status_plano === 'GRATUITO')>GRATUITO</option>
                                    <option value="PRO_ATIVO" @selected($usuario->status_plano === 'PRO_ATIVO')>PRO_ATIVO</option>
                                    <option value="EXPIRADO" @selected($usuario->status_plano === 'EXPIRADO')>EXPIRADO</option>
                                </select>
                                <input type="number" name="dias_validade" placeholder="Dias PRO" min="1" max="3650" style="width:95px;">
                                <button type="submit" class="btn btn-primary">Salvar</button>
                            </form>
                        </td>
                    </tr>
                @empty
                    <tr><td colspan="6" style="color:#64748b;">Nenhum motorista encontrado.</td></tr>
                @endforelse
            </tbody>
        </table>
        <div style="margin-top:16px;">{{ $usuarios->links() }}</div>
    </div>
@endsection
