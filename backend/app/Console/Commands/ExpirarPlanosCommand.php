<?php

namespace App\Console\Commands;

use App\Models\Usuario;
use Illuminate\Console\Command;

class ExpirarPlanosCommand extends Command
{
    protected $signature = 'rotasegura:expirar-planos';

    protected $description = 'Marca assinaturas PRO_ATIVO vencidas como EXPIRADO (compatível com Cron Job da Hostinger).';

    public function handle(): int
    {
        $total = Usuario::where('status_plano', Usuario::PLANO_PRO_ATIVO)
            ->whereNotNull('plano_expira_em')
            ->where('plano_expira_em', '<', now())
            ->update([
                'status_plano' => Usuario::PLANO_EXPIRADO,
                'atualizado_em' => now(),
            ]);

        $this->info("Planos expirados atualizados: {$total}");

        return self::SUCCESS;
    }
}
