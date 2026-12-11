<!DOCTYPE html>
<html lang="pt-BR">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Entrar — Painel Kias Tech</title>
    <style>
        body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; margin: 0; background: #0f172a; color: #0f172a; display: flex; min-height: 100vh; align-items: center; justify-content: center; }
        .box { width: 100%; max-width: 390px; background: #fff; border-radius: 14px; padding: 28px; box-shadow: 0 20px 50px rgba(0,0,0,0.35); }
        h1 { margin: 0 0 6px; font-size: 22px; }
        p { margin: 0 0 20px; color: #64748b; font-size: 14px; }
        label { display: block; font-size: 13px; font-weight: 600; margin-bottom: 5px; }
        input[type=email], input[type=password] { width: 100%; padding: 10px 12px; border: 1px solid #cbd5e1; border-radius: 8px; margin-bottom: 14px; font-size: 14px; box-sizing: border-box; }
        .btn { width: 100%; padding: 11px; border: none; border-radius: 9px; background: #2563eb; color: #fff; font-weight: 600; font-size: 15px; cursor: pointer; }
        .erro { background: #fee2e2; color: #991b1b; padding: 10px 12px; border-radius: 8px; font-size: 13px; margin-bottom: 14px; }
    </style>
</head>
<body>
    <form class="box" method="POST" action="{{ route('admin.entrar.post') }}">
        @csrf
        <h1>Painel Administrativo</h1>
        <p>Rota Segura · Kias Tech</p>
        @if ($errors->any())
            <div class="erro">{{ $errors->first() }}</div>
        @endif
        <label for="email">E-mail administrativo</label>
        <input id="email" type="email" name="email" value="{{ old('email') }}" required autofocus>
        <label for="senha">Senha</label>
        <input id="senha" type="password" name="senha" required>
        <label style="display:flex; align-items:center; gap:8px; font-weight:400; margin-bottom:16px;">
            <input type="checkbox" name="lembrar" value="1"> Manter conectado
        </label>
        <button type="submit" class="btn">Entrar no Painel</button>
    </form>
</body>
</html>
