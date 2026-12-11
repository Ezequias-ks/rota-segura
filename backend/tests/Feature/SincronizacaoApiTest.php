<?php

namespace Tests\Feature;

use App\Models\Usuario;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class SincronizacaoApiTest extends TestCase
{
    use RefreshDatabase;

    public function test_sincronizacao_bidirecional_normaliza_zonas_e_salva_veiculo(): void
    {
        $usuario = Usuario::create([
            'nome' => 'João Driver',
            'email' => 'joao@rotasegura.com.br',
            'senha_hash' => Hash::make('Senha123'),
            'cidade_uf_padrao' => 'Salvador/BA',
            'papel' => Usuario::PAPEL_MOTORISTA,
            'status_plano' => Usuario::PLANO_PRO_ATIVO,
        ]);

        $token = $usuario->createToken('android')->plainTextToken;

        $resp = $this->withToken($token)->postJson('/api/v1/sincronizacao', [
            'configuracao_veiculo' => [
                'preco_combustivel_centavos' => 619,
                'consumo_km_por_litro' => 9.5,
                'minimo_liquido_por_km_centavos' => 210,
                'minimo_liquido_por_hora_centavos' => 3500,
                'atualizado_em_ms' => 1765400000000,
            ],
            'zonas_risco' => [
                [
                    'uuid_zona_local' => 'uuid-teste-01',
                    'termo_ou_nome' => 'São Caetano — Beco',
                    'tipo_correspondencia' => 'BAIRRO',
                    'nivel_risco' => 2,
                    'cidade_uf' => 'Salvador/BA',
                    'ativo' => true,
                    'atualizado_em_ms' => 1765400000000,
                    'excluida' => false,
                ],
            ],
        ]);

        $resp->assertOk()
            ->assertJsonPath('configuracao_veiculo.preco_combustivel_centavos', 619)
            ->assertJsonPath('zonas_risco.0.texto_normalizado', 'sao caetano beco');

        $obter = $this->withToken($token)->getJson('/api/v1/sincronizacao');
        $obter->assertOk()->assertJsonCount(1, 'zonas_risco');
    }
}
