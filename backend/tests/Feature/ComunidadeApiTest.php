<?php

namespace Tests\Feature;

use App\Models\RelatoRiscoComunidade;
use App\Models\Usuario;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class ComunidadeApiTest extends TestCase
{
    use RefreshDatabase;

    public function test_relato_comunitario_agrupa_duplicados_e_filtra_verificados(): void
    {
        $usuario = Usuario::create([
            'nome' => 'Maria Driver',
            'email' => 'maria@rotasegura.com.br',
            'senha_hash' => Hash::make('Senha123'),
            'papel' => Usuario::PAPEL_MOTORISTA,
            'status_plano' => Usuario::PLANO_GRATUITO,
        ]);

        $token = $usuario->createToken('ios')->plainTextToken;

        $this->withToken($token)->postJson('/api/v1/comunidade/relatos', [
            'cidade_uf' => 'Salvador/BA',
            'bairro_ou_rua' => 'Águas Claras',
            'nivel_risco' => 2,
        ])->assertCreated();

        $this->withToken($token)->postJson('/api/v1/comunidade/relatos', [
            'cidade_uf' => 'Salvador/BA',
            'bairro_ou_rua' => 'aguas claras',
            'nivel_risco' => 2,
        ])->assertOk()->assertJsonPath('relato.total_relatos', 2);

        $this->withToken($token)->getJson('/api/v1/comunidade/relatos?cidade_uf=Salvador/BA')
            ->assertOk()
            ->assertJsonCount(0, 'relatos');

        RelatoRiscoComunidade::firstOrFail()->update(['status_verificacao' => RelatoRiscoComunidade::STATUS_VERIFICADO]);

        $this->withToken($token)->getJson('/api/v1/comunidade/relatos?cidade_uf=Salvador/BA')
            ->assertOk()
            ->assertJsonCount(1, 'relatos');
    }
}
