<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class ConfiguracaoVeiculoSinc extends Model
{
    public const CREATED_AT = null;
    public const UPDATED_AT = 'atualizado_em';

    protected $table = 'configuracoes_veiculo_sinc';

    protected $fillable = [
        'usuario_id',
        'preco_combustivel_centavos',
        'consumo_km_por_litro',
        'minimo_liquido_por_km_centavos',
        'minimo_liquido_por_hora_centavos',
        'atualizado_em_ms',
    ];

    protected function casts(): array
    {
        return [
            'preco_combustivel_centavos' => 'integer',
            'consumo_km_por_litro' => 'float',
            'minimo_liquido_por_km_centavos' => 'integer',
            'minimo_liquido_por_hora_centavos' => 'integer',
            'atualizado_em_ms' => 'integer',
            'atualizado_em' => 'datetime',
        ];
    }

    public function usuario(): BelongsTo
    {
        return $this->belongsTo(Usuario::class, 'usuario_id');
    }
}
