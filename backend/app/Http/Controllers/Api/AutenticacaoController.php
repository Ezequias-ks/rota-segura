<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Requests\Api\AtualizarPerfilRequest;
use App\Http\Requests\Api\CadastroRequest;
use App\Http\Requests\Api\LoginRequest;
use App\Http\Resources\ConfiguracaoVeiculoResource;
use App\Http\Resources\UsuarioResource;
use App\Models\ConfiguracaoVeiculoSinc;
use App\Models\Usuario;
use Illuminate\Http\JsonResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;

class AutenticacaoController extends Controller
{
    public function cadastrar(CadastroRequest $request): JsonResponse
    {
        $diasTrial = (int) config('app.dias_trial', 7);
        $statusPlano = $diasTrial > 0 ? Usuario::PLANO_PRO_ATIVO : Usuario::PLANO_GRATUITO;
        $expiraEm = $diasTrial > 0 ? now()->addDays($diasTrial) : null;

        $usuario = Usuario::create([
            'nome' => trim((string) $request->input('nome')),
            'email' => $request->input('email'),
            'senha_hash' => Hash::make((string) $request->input('senha')),
            'cidade_uf_padrao' => trim((string) $request->input('cidade_uf_padrao', '')),
            'papel' => Usuario::PAPEL_MOTORISTA,
            'status_plano' => $statusPlano,
            'plano_expira_em' => $expiraEm,
        ]);

        $configVeiculo = ConfiguracaoVeiculoSinc::create([
            'usuario_id' => $usuario->id,
            'preco_combustivel_centavos' => 589,
            'consumo_km_por_litro' => 10.0,
            'minimo_liquido_por_km_centavos' => 180,
            'minimo_liquido_por_hora_centavos' => 3000,
            'atualizado_em_ms' => (int) round(microtime(true) * 1000),
        ]);

        $dispositivo = trim((string) $request->input('dispositivo', 'app-mobile'));
        $token = $usuario->createToken($dispositivo ?: 'app-mobile')->plainTextToken;

        return response()->json([
            'mensagem' => 'Conta criada com sucesso.',
            'token' => $token,
            'usuario' => new UsuarioResource($usuario),
            'configuracao_veiculo' => new ConfiguracaoVeiculoResource($configVeiculo),
        ], 201);
    }

    public function entrar(LoginRequest $request): JsonResponse
    {
        /** @var Usuario|null $usuario */
        $usuario = Usuario::where('email', $request->input('email'))->first();

        if ($usuario === null || ! Hash::check((string) $request->input('senha'), $usuario->senha_hash)) {
            return response()->json([
                'mensagem' => 'E-mail ou senha inválidos.',
            ], 401);
        }

        $dispositivo = trim((string) $request->input('dispositivo', 'app-mobile'));
        $token = $usuario->createToken($dispositivo ?: 'app-mobile')->plainTextToken;

        $configVeiculo = $usuario->configuracaoVeiculo;

        return response()->json([
            'mensagem' => 'Login realizado com sucesso.',
            'token' => $token,
            'usuario' => new UsuarioResource($usuario),
            'configuracao_veiculo' => $configVeiculo ? new ConfiguracaoVeiculoResource($configVeiculo) : null,
        ]);
    }

    public function eu(Request $request): JsonResponse
    {
        /** @var Usuario $usuario */
        $usuario = $request->user();

        return response()->json([
            'usuario' => new UsuarioResource($usuario),
        ]);
    }

    public function atualizarPerfil(AtualizarPerfilRequest $request): JsonResponse
    {
        /** @var Usuario $usuario */
        $usuario = $request->user();

        if ($request->filled('nova_senha')) {
            if (! Hash::check((string) $request->input('senha_atual'), $usuario->senha_hash)) {
                return response()->json([
                    'mensagem' => 'A senha atual informada está incorreta.',
                ], 422);
            }
            $usuario->senha_hash = Hash::make((string) $request->input('nova_senha'));
        }

        if ($request->has('nome')) {
            $usuario->nome = trim((string) $request->input('nome'));
        }

        if ($request->has('cidade_uf_padrao')) {
            $usuario->cidade_uf_padrao = trim((string) $request->input('cidade_uf_padrao', ''));
        }

        $usuario->save();

        return response()->json([
            'mensagem' => 'Perfil atualizado com sucesso.',
            'usuario' => new UsuarioResource($usuario),
        ]);
    }

    public function sair(Request $request): JsonResponse
    {
        $tokenAtual = $request->user()?->currentAccessToken();
        if ($tokenAtual !== null) {
            $tokenAtual->delete();
        }

        return response()->json([
            'mensagem' => 'Sessão encerrada com sucesso.',
        ]);
    }

    public function sairTodosDispositivos(Request $request): JsonResponse
    {
        $request->user()?->tokens()->delete();

        return response()->json([
            'mensagem' => 'Todas as sessões foram encerradas.',
        ]);
    }

    public function excluirConta(Request $request): JsonResponse
    {
        /** @var Usuario $usuario */
        $usuario = $request->user();
        $usuario->tokens()->delete();
        $usuario->delete();

        return response()->json([
            'mensagem' => 'Conta e dados sincronizados removidos conforme LGPD.',
        ]);
    }
}
