<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class GarantirAdminMiddleware
{
    public function handle(Request $request, Closure $next): Response
    {
        $usuario = $request->user();

        if ($usuario === null || ! $usuario->ehAdmin()) {
            abort(403, 'Acesso restrito ao painel administrativo da Kias Tech.');
        }

        return $next($request);
    }
}
