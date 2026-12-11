<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('configuracoes_veiculo_sinc', function (Blueprint $table): void {
            $table->id();
            $table->foreignId('usuario_id')->unique()->constrained('usuarios')->cascadeOnDelete();
            $table->unsignedInteger('preco_combustivel_centavos')->default(589);
            $table->decimal('consumo_km_por_litro', 5, 2)->default(10.00);
            $table->unsignedInteger('minimo_liquido_por_km_centavos')->default(180);
            $table->unsignedInteger('minimo_liquido_por_hora_centavos')->default(3000);
            $table->unsignedBigInteger('atualizado_em_ms')->default(0);
            $table->timestamp('atualizado_em')->nullable();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('configuracoes_veiculo_sinc');
    }
};
