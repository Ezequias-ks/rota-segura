<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\RelatoComunidadeRequest;
use App\Http\Resources\RelatoComunidadeResource;
use App\Models\RelatoRiscoComunidade;
use App\Support\NormalizadorTexto;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;

class ComunidadeController extends Controller
{
    public function listar(Request $request): JsonResponse
    {
        $cidade = trim((string) $request->query('cidade_uf', ''));

        $consulta = RelatoRiscoComunidade::where('status_verificacao', RelatoRiscoComunidade::STATUS_VERIFICADO);
        if ($cidade !== '') {
            $consulta->where('cidade_uf', $cidade);
        }

        $relatos = $consulta->orderByDesc('total_relatos')
            ->orderBy('bairro_ou_rua')
            ->limit(150)
            ->get();

        return response()->json([
            'relatos' => RelatoComunidadeResource::collection($relatos),
        ]);
    }

    public function relatar(RelatoComunidadeRequest $request): JsonResponse
    {
        $cidadeUf = trim((string) $request->input('cidade_uf'));
        $bairroOuRua = trim((string) $request->input('bairro_ou_rua'));
        $normalizado = NormalizadorTexto::normalizar($bairroOuRua);
        $nivelRisco = (int) $request->input('nivel_risco', 2);

        $existente = RelatoRiscoComunidade::where('cidade_uf', $cidadeUf)
            ->where('texto_normalizado', $normalizado)
            ->first();

        if ($existente !== null) {
            $existente->increment('total_relatos');
            if ($nivelRisco > $existente->nivel_risco) {
                $existente->nivel_risco = $nivelRisco;
                $existente->save();
            }
            $existente->refresh();

            return response()->json([
                'mensagem' => 'Relato somado ao registro da comunidade.',
                'relato' => new RelatoComunidadeResource($existente),
            ]);
        }

        $relato = RelatoRiscoComunidade::create([
            'usuario_id' => $request->user()?->id,
            'cidade_uf' => $cidadeUf,
            'bairro_ou_rua' => $bairroOuRua,
            'texto_normalizado' => $normalizado,
            'nivel_risco' => $nivelRisco,
            'total_relatos' => 1,
            'status_verificacao' => RelatoRiscoComunidade::STATUS_PENDENTE,
        ]);

        return response()->json([
            'mensagem' => 'Relato enviado para moderação da Kias Tech.',
            'relato' => new RelatoComunidadeResource($relato),
        ], 201);
    }
}
