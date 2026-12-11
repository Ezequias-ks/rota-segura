<?php

namespace App\Providers;

use Illuminate\Cache\RateLimiting\Limit;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\RateLimiter;
use Illuminate\Support\ServiceProvider;

class AppServiceProvider extends ServiceProvider
{
    public function register(): void
    {
        //
    }

    public function boot(): void
    {
        RateLimiter::for('api', function (Request $request): Limit {
            $chave = $request->user()?->id ?: $request->ip();
            return Limit::perMinute(120)->by((string) $chave);
        });

        RateLimiter::for('autenticacao', function (Request $request): Limit {
            $email = mb_strtolower((string) $request->input('email', ''));
            return Limit::perMinute(10)->by($email.'|'.$request->ip());
        });
    }
}
