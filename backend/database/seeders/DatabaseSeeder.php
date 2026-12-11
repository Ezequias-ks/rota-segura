<?php

namespace Database\Seeders;

use App\Models\RelatoRiscoComunidade;
use App\Models\Usuario;
use App\Support\NormalizadorTexto;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;

class DatabaseSeeder extends Seeder
{
    public function run(): void
    {
        $emailAdmin = env('ADMIN_INICIAL_EMAIL', 'admin@kiastech.com.br');
        $senhaAdmin = env('ADMIN_INICIAL_SENHA', 'TrocarSenha@2026');

        Usuario::firstOrCreate(
            ['email' => $emailAdmin],
            [
                'nome' => 'Administrador Kias Tech',
                'senha_hash' => Hash::make($senhaAdmin),
                'cidade_uf_padrao' => 'Salvador/BA',
                'papel' => Usuario::PAPEL_ADMIN,
                'status_plano' => Usuario::PLANO_PRO_ATIVO,
                'plano_expira_em' => null,
            ]
        );

        $exemplosComunidade = [
            ['Salvador/BA', 'Subúrbio Ferroviário', 2],
            ['São Paulo/SP', 'Cracolândia - Centro', 2],
            ['Rio de Janeiro/RJ', 'Acesso Complexo do Alemão', 2],
        ];

        foreach ($exemplosComunidade as [$cidade, $local, $nivel]) {
            RelatoRiscoComunidade::firstOrCreate(
                [
                    'cidade_uf' => $cidade,
                    'texto_normalizado' => NormalizadorTexto::normalizar($local),
                ],
                [
                    'bairro_ou_rua' => $local,
                    'nivel_risco' => $nivel,
                    'total_relatos' => 3,
                    'status_verificacao' => RelatoRiscoComunidade::STATUS_VERIFICADO,
                ]
            );
        }
    }
}
