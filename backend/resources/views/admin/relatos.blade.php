@extends('admin.layout')

@section('titulo', 'Moderação de Risco — Rota Segura Admin')

@section('conteudo')
    <div class="card">
        <form method="GET" action="{{ route('admin.relatos') }}" class="inline">
            <select name="status">
                <option value="">Todos os status</option>
                <option value="PENDENTE" @selected($status === 'PENDENTE')>PENDENTE</option>
                <option value="VERIFICADO" @selected($status === 'VERIFICADO')>VERIFICADO</option>
                <option value="REJEITADO" @selected($status === 'REJEITADO')>REJEITADO</option>
            </select>
            <button type="submit" class="btn btn-primary">Filtrar</button>
        </form>
    </div>

    <div class="card">
        <table>
            <thead>
                <tr>
                    <th>Cidade/UF</th>
                    <th>Bairro ou Rua</th>
                    <th>Nível</th>
                    <th>Relatos</th>
                    <th>Status</th>
                    <th>Moderação</th>
                </tr>
            </thead>
            <tbody>
                @forelse ($relatos as $relato)
                    <tr>
                        <td>{{ $relato->cidade_uf }}</td>
                        <td>
                            <strong>{{ $relato->bairro_ou_rua }}</strong><br>
                            <small style="color:#64748b;">{{ $relato->texto_normalizado }}</small>
                        </td>
                        <td>{{ $relato->nivel_risco === 2 ? 'Crítico' : 'Atenção' }}</td>
                        <td>{{ $relato->total_relatos }}</td>
                        <td>
                            <span class="badge {{ $relato->status_verificacao === 'VERIFICADO' ? 'badge-green' : ($relato->status_verificacao === 'REJEITADO' ? 'badge-red' : 'badge-yellow') }}">
                                {{ $relato->status_verificacao }}
                            </span>
                        </td>
                        <td>
                            <form class="inline" method="POST" action="{{ route('admin.relatos.moderar', $relato) }}">
                                @csrf
                                @method('PATCH')
                                <button type="submit" name="status_verificacao" value="VERIFICADO" class="btn btn-success">Aprovar</button>
                                <button type="submit" name="status_verificacao" value="REJEITADO" class="btn btn-danger">Rejeitar</button>
                            </form>
                        </td>
                    </tr>
                @empty
                    <tr><td colspan="6" style="color:#64748b;">Nenhum relato encontrado.</td></tr>
                @endforelse
            </tbody>
        </table>
        <div style="margin-top:16px;">{{ $relatos->links() }}</div>
    </div>
@endsection
