<?php

use App\Http\Controllers\Admin\AdminAuthController;
use App\Http\Controllers\Admin\AdminPainelController;
use Illuminate\Support\Facades\Route;

Route::get('/', function () {
    return view('inicio');
});

Route::prefix('admin')->name('admin.')->group(function (): void {
    Route::get('/entrar', [AdminAuthController::class, 'formularioEntrar'])->name('entrar');
    Route::post('/entrar', [AdminAuthController::class, 'entrar'])->name('entrar.post');
    Route::post('/sair', [AdminAuthController::class, 'sair'])->name('sair');

    Route::middleware(['auth', 'admin'])->group(function (): void {
        Route::get('/', [AdminPainelController::class, 'index'])->name('painel');
        Route::get('/usuarios', [AdminPainelController::class, 'usuarios'])->name('usuarios');
        Route::patch('/usuarios/{usuario}/plano', [AdminPainelController::class, 'atualizarPlanoUsuario'])->name('usuarios.plano');
        Route::get('/relatos', [AdminPainelController::class, 'relatos'])->name('relatos');
        Route::patch('/relatos/{relato}/moderar', [AdminPainelController::class, 'moderarRelato'])->name('relatos.moderar');
    });
});
