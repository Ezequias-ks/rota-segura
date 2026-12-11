<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('relatos_risco_comunidade', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('usuario_id')->nullable()->constrained('usuarios')->nullOnDelete();
            $table->string('cidade_uf', 100);
            $table->string('bairro_ou_rua', 160);
            $table->string('texto_normalizado', 160);
            $table->unsignedTinyInteger('nivel_risco')->default(2);
            $table->unsignedInteger('total_relatos')->default(1);
            $table->enum('status_verificacao', ['PENDENTE', 'VERIFICADO', 'REJEITADO'])->default('PENDENTE');
            $table->timestamp('atualizado_em')->nullable();

            $table->unique(['cidade_uf', 'texto_normalizado'], 'uq_relato_cidade_termo');
            $table->index(['status_verificacao', 'cidade_uf'], 'idx_relato_status_cidade');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('relatos_risco_comunidade');
    }
};
