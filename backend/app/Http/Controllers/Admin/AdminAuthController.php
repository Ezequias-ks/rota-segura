<?php

namespace App\Http\Controllers\Admin;

use App\Http\Controllers\Controller;
use App\Models\Usuario;
use Illuminate\Http\RedirectResponse;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Hash;
use Illuminate\View\View;

class AdminAuthController extends Controller
{
    public function formularioEntrar(): View|RedirectResponse
    {
        if (Auth::check() && Auth::user()?->ehAdmin()) {
            return redirect()->route('admin.painel');
        }

        return view('admin.entrar');
    }

    public function entrar(Request $request): RedirectResponse
    {
        $credenciais = $request->validate([
            'email' => ['required', 'email'],
            'senha' => ['required', 'string'],
        ]);

        /** @var Usuario|null $usuario */
        $usuario = Usuario::where('email', mb_strtolower(trim($credenciais['email'])))->first();

        if ($usuario === null || ! Hash::check($credenciais['senha'], $usuario->senha_hash) || ! $usuario->ehAdmin()) {
            return back()
                ->withInput($request->only('email'))
                ->withErrors(['email' => 'Credenciais inválidas ou sem permissão administrativa.']);
        }

        Auth::login($usuario, $request->boolean('lembrar'));
        $request->session()->regenerate();

        return redirect()->intended(route('admin.painel'));
    }

    public function sair(Request $request): RedirectResponse
    {
        Auth::logout();
        $request->session()->invalidate();
        $request->session()->regenerateToken();

        return redirect()->route('admin.entrar');
    }
}
