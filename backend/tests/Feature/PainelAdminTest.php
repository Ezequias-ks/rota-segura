<?php

namespace Tests\Feature;

use App\Models\Usuario;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class PainelAdminTest extends TestCase
{
    use RefreshDatabase;

    public function test_motorista_comum_nao_acessa_painel_admin_e_admin_acessa(): void
    {
        $motorista = Usuario::create([
            'nome' => 'Motorista',
            'email' => 'driver@rotasegura.com.br',
            'senha_hash' => Hash::make('Senha123'),
            'papel' => Usuario::PAPEL_MOTORISTA,
            'status_plano' => Usuario::PLANO_GRATUITO,
        ]);

        $admin = Usuario::create([
            'nome' => 'Admin',
            'email' => 'admin@kiastech.com.br',
            'senha_hash' => Hash::make('Admin123'),
            'papel' => Usuario::PAPEL_ADMIN,
            'status_plano' => Usuario::PLANO_PRO_ATIVO,
        ]);

        $this->actingAs($motorista)->get('/admin')->assertForbidden();
        $this->actingAs($admin)->get('/admin')->assertOk();

        $this->actingAs($admin)->patch("/admin/usuarios/{$motorista->id}/plano", [
            'status_plano' => Usuario::PLANO_PRO_ATIVO,
            'dias_validade' => 30,
        ])->assertRedirect();

        $this->assertEquals(Usuario::PLANO_PRO_ATIVO, $motorista->fresh()->status_plano);
    }
}
