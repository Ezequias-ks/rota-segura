<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('zonas_risco_usuario_sinc', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('usuario_id')->constrained('usuarios')->cascadeOnDelete();
            $table->string('uuid_zona_local', 64);
            $table->string('termo_ou_nome', 160);
            $table->string('texto_normalizado', 160);
            $table->enum('tipo_correspondencia', ['RUA_EXATA', 'BAIRRO', 'PALAVRA_CHAVE'])->default('PALAVRA_CHAVE');
            $table->unsignedTinyInteger('nivel_risco')->default(2);
            $table->string('cidade_uf', 100)->default('');
            $table->boolean('ativo')->default(true);
            $table->unsignedBigInteger('atualizado_em_ms')->default(0);
            $table->timestamp('excluido_em')->nullable();
            $table->timestamp('atualizado_em')->nullable();

            $table->unique(['usuario_id', 'uuid_zona_local'], 'uq_zona_usuario_uuid');
            $table->index(['usuario_id', 'ativo'], 'idx_zona_usuario_ativo');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('zonas_risco_usuario_sinc');
    }
};
