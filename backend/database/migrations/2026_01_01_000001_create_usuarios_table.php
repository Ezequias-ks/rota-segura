<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('usuarios', function (Blueprint $table): void {
            $table->id();
            $table->string('nome', 120);
            $table->string('email', 190)->unique();
            $table->string('senha_hash');
            $table->string('cidade_uf_padrao', 100)->default('');
            $table->enum('papel', ['MOTORISTA', 'ADMIN'])->default('MOTORISTA');
            $table->enum('status_plano', ['GRATUITO', 'PRO_ATIVO', 'EXPIRADO'])->default('GRATUITO');
            $table->dateTime('plano_expira_em')->nullable();
            $table->rememberToken();
            $table->timestamp('criado_em')->nullable();
            $table->timestamp('atualizado_em')->nullable();

            $table->index(['status_plano', 'plano_expira_em'], 'idx_usuarios_plano_expiracao');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('usuarios');
    }
};
