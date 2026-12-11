<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Rota Segura — Kias Tech</title>
    <style>
        body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 0; background: #0b1220; color: #f8fafc; display: flex; min-height: 100vh; align-items: center; justify-content: center; }
        .card { max-width: 560px; padding: 36px; background: #111a2e; border: 1px solid #1e293b; border-radius: 16px; box-shadow: 0 20px 50px rgba(0,0,0,0.4); }
        h1 { margin: 0 0 8px; font-size: 28px; }
        p { color: #94a3b8; line-height: 1.6; }
        .badge { display: inline-block; padding: 4px 10px; border-radius: 999px; background: #0f766e; color: #ccfbf1; font-size: 12px; font-weight: 600; margin-bottom: 14px; }
        .actions { display: flex; gap: 12px; margin-top: 24px; flex-wrap: wrap; }
        a { text-decoration: none; padding: 11px 18px; border-radius: 10px; font-weight: 600; font-size: 14px; }
        .btn-primary { background: #2563eb; color: #fff; }
        .btn-secondary { background: #1e293b; color: #e2e8f0; border: 1px solid #334155; }
    </style>
</head>
<body>
    <main class="card">
        <span class="badge">Kias Tech · Backend Laravel 13</span>
        <h1>Rota Segura API &amp; Painel</h1>
        <p>Assistente inteligente de viabilidade financeira (custo real de combustível) e escudo de áreas de risco para motoristas de aplicativo.</p>
        <div class="actions">
            <a class="btn-primary" href="{{ route('admin.painel') }}">Painel Administrativo</a>
            <a class="btn-secondary" href="{{ url('/api/v1/saude') }}">Status da API (JSON)</a>
        </div>
    </main>
</body>
</html>
