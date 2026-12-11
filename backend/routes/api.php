<?php

use App\Http\Controllers\Api\AutenticacaoController;
use App\Http\Controllers\Api\ComunidadeController;
use App\Http\Controllers\Api\SincronizacaoController;
use Illuminate\Support\Facades\Route;

Route::prefix('v1')->group(function (): void {
    Route::get('/saude', function () {
        return response()->json([
            'status' => 'ok',
            'servico' => 'Rota Segura API',
            'versao' => '1.0.0',
            'horario_servidor' => now()->toIso8601String(),
        ]);
    });

    Route::middleware('throttle:autenticacao')->prefix('auth')->group(function (): void {
        Route::post('/cadastro', [AutenticacaoController::class, 'cadastrar']);
        Route::post('/login', [AutenticacaoController::class, 'entrar']);
    });

    Route::middleware(['auth:sanctum', 'throttle:api'])->group(function (): void {
        Route::prefix('auth')->group(function (): void {
            Route::get('/eu', [AutenticacaoController::class, 'eu']);
            Route::put('/perfil', [AutenticacaoController::class, 'atualizarPerfil']);
            Route::post('/logout', [AutenticacaoController::class, 'sair']);
            Route::post('/logout-todos', [AutenticacaoController::class, 'sairTodosDispositivos']);
            Route::delete('/conta', [AutenticacaoController::class, 'excluirConta']);
        });

        Route::get('/sincronizacao', [SincronizacaoController::class, 'obter']);
        Route::post('/sincronizacao', [SincronizacaoController::class, 'sincronizar']);

        Route::get('/comunidade/relatos', [ComunidadeController::class, 'listar']);
        Route::post('/comunidade/relatos', [ComunidadeController::class, 'relatar']);
    });
});
