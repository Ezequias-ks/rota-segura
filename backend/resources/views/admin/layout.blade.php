<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>@yield('titulo', 'Painel Admin — Rota Segura')</title>
    <style>
        * { box-sizing: border-box; }
        body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 0; background: #f1f5f9; color: #0f172a; }
        header { background: #0f172a; color: #fff; padding: 14px 24px; display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
        .brand { font-weight: 700; font-size: 17px; }
        nav { display: flex; gap: 16px; align-items: center; flex-wrap: wrap; }
        nav a { color: #cbd5e1; text-decoration: none; font-size: 14px; font-weight: 500; }
        nav a:hover { color: #fff; }
        main { max-width: 1120px; margin: 24px auto; padding: 0 16px; }
        .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 14px; margin-bottom: 24px; }
        .card { background: #fff; border-radius: 12px; padding: 18px; border: 1px solid #e2e8f0; margin-bottom: 20px; }
        .metric-label { font-size: 12px; color: #64748b; text-transform: uppercase; letter-spacing: 0.04em; }
        .metric-val { font-size: 28px; font-weight: 700; margin-top: 6px; }
        table { width: 100%; border-collapse: collapse; font-size: 14px; }
        th, td { text-align: left; padding: 10px 12px; border-bottom: 1px solid #e2e8f0; }
        th { font-size: 12px; text-transform: uppercase; color: #64748b; }
        .badge { display: inline-block; padding: 3px 9px; border-radius: 999px; font-size: 12px; font-weight: 600; }
        .badge-green { background: #dcfce7; color: #166534; }
        .badge-yellow { background: #fef9c3; color: #854d0e; }
        .badge-red { background: #fee2e2; color: #991b1b; }
        .badge-gray { background: #e2e8f0; color: #334155; }
        .alert { padding: 12px 16px; border-radius: 10px; background: #dcfce7; color: #166534; margin-bottom: 16px; font-weight: 500; }
        .btn { padding: 7px 12px; border-radius: 8px; border: none; cursor: pointer; font-size: 13px; font-weight: 600; }
        .btn-primary { background: #2563eb; color: #fff; }
        .btn-danger { background: #dc2626; color: #fff; }
        .btn-success { background: #16a34a; color: #fff; }
        .btn-outline { background: transparent; border: 1px solid #475569; color: #e2e8f0; }
        input, select { padding: 7px 10px; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 13px; }
        form.inline { display: inline-flex; gap: 6px; align-items: center; flex-wrap: wrap; }
    </style>
</head>
<body>
    <header>
        <div class="brand">Rota Segura · Admin Kias Tech</div>
        <nav>
            <a href="{{ route('admin.painel') }}">Visão Geral</a>
            <a href="{{ route('admin.usuarios') }}">Motoristas &amp; Planos</a>
            <a href="{{ route('admin.relatos') }}">Moderação de Risco</a>
            <form method="POST" action="{{ route('admin.sair') }}" style="margin:0;">
                @csrf
                <button type="submit" class="btn btn-outline">Sair</button>
            </form>
        </nav>
    </header>
    <main>
        @if (session('sucesso'))
            <div class="alert">{{ session('sucesso') }}</div>
        @endif
        @yield('conteudo')
    </main>
</body>
</html>
