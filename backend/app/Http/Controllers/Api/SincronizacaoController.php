<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\SincronizacaoRequest;
use App\Http\Resources\ConfiguracaoVeiculoResource;
use App\Http\Resources\RelatoComunidadeResource;
use App\Http\Resources\UsuarioResource;
use App\Http\Resources\ZonaRiscoResource;
use App\Models\ConfiguracaoVeiculoSinc;
use App\Models\RelatoRiscoComunidade;
use App\Models\Usuario;
use App\Models\ZonaRiscoUsuarioSinc;
use App\Support\NormalizadorTexto;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class SincronizacaoController extends Controller
{
    public function obter(Request $request): JsonResponse
    {
        /** @var Usuario $usuario */
        $usuario = $request->user();

        $zonas = $usuario->zonasRisco()
            ->orderByDesc('nivel_risco')
            ->orderBy('termo_ou_nome')
            ->get();

        $config = $usuario->configuracaoVeiculo;

        $cidadeFiltro = trim((string) $request->query('cidade_uf', $usuario->cidade_uf_padrao));
        $relatosQuery = RelatoRiscoComunidade::where('status_verificacao', RelatoRiscoComunidade::STATUS_VERIFICADO);
        if ($cidadeFiltro !== '') {
            $relatosQuery->where('cidade_uf', $cidadeFiltro);
        }
        $relatos = $relatosQuery->orderByDesc('total_relatos')->limit(100)->get();

        return response()->json([
            'servidor_em_ms' => (int) round(microtime(true) * 1000),
            'usuario' => new UsuarioResource($usuario),
            'configuracao_veiculo' => $config ? new ConfiguracaoVeiculoResource($config) : null,
            'zonas_risco' => ZonaRiscoResource::collection($zonas),
            'relatos_comunidade' => RelatoComunidadeResource::collection($relatos),
        ]);
    }

    public function sincronizar(SincronizacaoRequest $request): JsonResponse
    {
        /** @var Usuario $usuario */
        $usuario = $request->user();

        DB::transaction(function () use ($request, $usuario): void {
            if ($request->filled('configuracao_veiculo')) {
                $dados = $request->input('configuracao_veiculo');
                $atualizadoEmMs = (int) ($dados['atualizado_em_ms'] ?? round(microtime(true) * 1000));

                $existente = ConfiguracaoVeiculoSinc::where('usuario_id', $usuario->id)->first();
                if ($existente === null || $atualizadoEmMs >= $existente->atualizado_em_ms) {
                    ConfiguracaoVeiculoSinc::updateOrCreate(
                        ['usuario_id' => $usuario->id],
                        [
                            'preco_combustivel_centavos' => (int) $dados['preco_combustivel_centavos'],
                            'consumo_km_por_litro' => (float) $dados['consumo_km_por_litro'],
                            'minimo_liquido_por_km_centavos' => (int) $dados['minimo_liquido_por_km_centavos'],
                            'minimo_liquido_por_hora_centavos' => (int) $dados['minimo_liquido_por_hora_centavos'],
                            'atualizado_em_ms' => $atualizadoEmMs,
                        ]
                    );
                }
            }

            foreach ($request->input('zonas_risco', []) as $item) {
                $uuid = (string) $item['uuid_zona_local'];
                $atualizadoEmMs = (int) $item['atualizado_em_ms'];
                $excluida = (bool) ($item['excluida'] ?? false);
                $termo = trim((string) $item['termo_ou_nome']);

                $existente = ZonaRiscoUsuarioSinc::where('usuario_id', $usuario->id)
                    ->where('uuid_zona_local', $uuid)
                    ->first();

                if ($existente !== null && $existente->atualizado_em_ms > $atualizadoEmMs) {
                    continue;
                }

                ZonaRiscoUsuarioSinc::updateOrCreate(
                    [
                        'usuario_id' => $usuario->id,
                        'uuid_zona_local' => $uuid,
                    ],
                    [
                        'termo_ou_nome' => $termo,
                        'texto_normalizado' => NormalizadorTexto::normalizar($termo),
                        'tipo_correspondencia' => $item['tipo_correspondencia'],
                        'nivel_risco' => (int) $item['nivel_risco'],
                        'cidade_uf' => trim((string) ($item['cidade_uf'] ?? '')),
                        'ativo' => $excluida ? false : (bool) $item['ativo'],
                        'atualizado_em_ms' => $atualizadoEmMs,
                        'excluido_em' => $excluida ? now() : null,
                    ]
                );
            }
        });

        $usuario->refresh();
        $zonas = $usuario->zonasRisco()->orderByDesc('nivel_risco')->orderBy('termo_ou_nome')->get();
        $config = $usuario->configuracaoVeiculo;

        return response()->json([
            'mensagem' => 'Sincronização concluída.',
            'servidor_em_ms' => (int) round(microtime(true) * 1000),
            'usuario' => new UsuarioResource($usuario),
            'configuracao_veiculo' => $config ? new ConfiguracaoVeiculoResource($config) : null,
            'zonas_risco' => ZonaRiscoResource::collection($zonas),
        ]);
    }
}
