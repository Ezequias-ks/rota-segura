<?php

namespace Tests\Feature;

use App\Models\Usuario;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Tests\TestCase;

class AutenticacaoApiTest extends TestCase
{
    use RefreshDatabase;

    public function test_motorista_consegue_cadastrar_entrar_e_sair(): void
    {
        $cadastro = $this->postJson('/api/v1/auth/cadastro', [
            'nome' => 'Carlos Motorista',
            'email' => 'carlos@rotasegura.com.br',
            'senha' => 'Segredo123',
            'cidade_uf_padrao' => 'Salvador/BA',
            'dispositivo' => 'android-teste',
        ]);

        $cadastro->assertCreated()
            ->assertJsonStructure(['token', 'usuario' => ['id', 'nome', 'email', 'status_plano'], 'configuracao_veiculo']);

        $token = $cadastro->json('token');

        $eu = $this->withToken($token)->getJson('/api/v1/auth/eu');
        $eu->assertOk()->assertJsonPath('usuario.email', 'carlos@rotasegura.com.br');

        $sair = $this->withToken($token)->postJson('/api/v1/auth/logout');
        $sair->assertOk();

        $this->assertDatabaseCount('personal_access_tokens', 0);

        $login = $this->postJson('/api/v1/auth/login', [
            'email' => 'carlos@rotasegura.com.br',
            'senha' => 'Segredo123',
        ]);
        $login->assertOk()->assertJsonStructure(['token', 'usuario']);
    }

    public function test_login_invalido_retorna_401(): void
    {
        Usuario::create([
            'nome' => 'Ana',
            'email' => 'ana@rotasegura.com.br',
            'senha_hash' => Hash::make('Correta123'),
            'papel' => Usuario::PAPEL_MOTORISTA,
            'status_plano' => Usuario::PLANO_GRATUITO,
        ]);

        $resp = $this->postJson('/api/v1/auth/login', [
            'email' => 'ana@rotasegura.com.br',
            'senha' => 'Errada999',
        ]);

        $resp->assertStatus(401);
    }
}
