<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\RelatoRiscoComunidade;
use App\Models\Usuario;
use App\Models\ZonaRiscoUsuarioSinc;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;
use Illuminate\View\View;

class AdminPainelController extends Controller
{
    public function index(): View
    {
        $metricas = [
            'total_usuarios' => Usuario::where('papel', Usuario::PAPEL_MOTORISTA)->count(),
            'pro_ativos' => Usuario::where('status_plano', Usuario::PLANO_PRO_ATIVO)->count(),
            'gratuitos' => Usuario::where('status_plano', Usuario::PLANO_GRATUITO)->count(),
            'expirados' => Usuario::where('status_plano', Usuario::PLANO_EXPIRADO)->count(),
            'zonas_sincronizadas' => ZonaRiscoUsuarioSinc::whereNull('excluido_em')->count(),
            'relatos_pendentes' => RelatoRiscoComunidade::where('status_verificacao', RelatoRiscoComunidade::STATUS_PENDENTE)->count(),
            'relatos_verificados' => RelatoRiscoComunidade::where('status_verificacao', RelatoRiscoComunidade::STATUS_VERIFICADO)->count(),
        ];

        $ultimosUsuarios = Usuario::where('papel', Usuario::PAPEL_MOTORISTA)
            ->orderByDesc('criado_em')
            ->limit(10)
            ->get();

        $relatosPendentes = RelatoRiscoComunidade::where('status_verificacao', RelatoRiscoComunidade::STATUS_PENDENTE)
            ->orderByDesc('total_relatos')
            ->limit(10)
            ->get();

        return view('admin.painel', compact('metricas', 'ultimosUsuarios', 'relatosPendentes'));
    }

    public function usuarios(Request $request): View
    {
        $busca = trim((string) $request->query('busca', ''));
        $plano = trim((string) $request->query('plano', ''));

        $consulta = Usuario::withCount('zonasRisco')
            ->where('papel', Usuario::PAPEL_MOTORISTA);

        if ($busca !== '') {
            $consulta->where(function ($q) use ($busca): void {
                $q->where('nome', 'like', "%{$busca}%")
                    ->orWhere('email', 'like', "%{$busca}%")
                    ->orWhere('cidade_uf_padrao', 'like', "%{$busca}%");
            });
        }

        if ($plano !== '') {
            $consulta->where('status_plano', $plano);
        }

        $usuarios = $consulta->orderByDesc('criado_em')->paginate(20)->withQueryString();

        return view('admin.usuarios', compact('usuarios', 'busca', 'plano'));
    }

    public function atualizarPlanoUsuario(Request $request, Usuario $usuario): RedirectResponse
    {
        $dados = $request->validate([
            'status_plano' => ['required', Rule::in([Usuario::PLANO_GRATUITO, Usuario::PLANO_PRO_ATIVO, Usuario::PLANO_EXPIRADO])],
            'dias_validade' => ['nullable', 'integer', 'min:1', 'max:3650'],
        ]);

        $usuario->status_plano = $dados['status_plano'];
        if ($dados['status_plano'] === Usuario::PLANO_PRO_ATIVO && ! empty($dados['dias_validade'])) {
            $usuario->plano_expira_em = now()->addDays((int) $dados['dias_validade']);
        } elseif ($dados['status_plano'] !== Usuario::PLANO_PRO_ATIVO) {
            $usuario->plano_expira_em = $dados['status_plano'] === Usuario::PLANO_EXPIRADO ? now() : null;
        }
        $usuario->save();

        return back()->with('sucesso', "Plano de {$usuario->nome} atualizado para {$usuario->status_plano}.");
    }

    public function relatos(Request $request): View
    {
        $status = trim((string) $request->query('status', ''));

        $consulta = RelatoRiscoComunidade::with('autor');
        if ($status !== '') {
            $consulta->where('status_verificacao', $status);
        }

        $relatos = $consulta->orderByDesc('total_relatos')->orderByDesc('atualizado_em')->paginate(25)->withQueryString();

        return view('admin.relatos', compact('relatos', 'status'));
    }

    public function moderarRelato(Request $request, RelatoRiscoComunidade $relato): RedirectResponse
    {
        $dados = $request->validate([
            'status_verificacao' => ['required', Rule::in([
                RelatoRiscoComunidade::STATUS_PENDENTE,
                RelatoRiscoComunidade::STATUS_VERIFICADO,
                RelatoRiscoComunidade::STATUS_REJEITADO,
            ])],
        ]);

        $relato->status_verificacao = $dados['status_verificacao'];
        $relato->save();

        return back()->with('sucesso', "Relato \"{$relato->bairro_ou_rua}\" atualizado para {$relato->status_verificacao}.");
    }
}
