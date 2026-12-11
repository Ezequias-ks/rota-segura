<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class ZonaRiscoUsuarioSinc extends Model
{
    public const CREATED_AT = null;
    public const UPDATED_AT = 'atualizado_em';

    protected $table = 'zonas_risco_usuario_sinc';

    protected $fillable = [
        'usuario_id',
        'uuid_zona_local',
        'termo_ou_nome',
        'texto_normalizado',
        'tipo_correspondencia',
        'nivel_risco',
        'cidade_uf',
        'ativo',
        'atualizado_em_ms',
        'excluido_em',
    ];

    protected function casts(): array
    {
        return [
            'nivel_risco' => 'integer',
            'ativo' => 'boolean',
            'atualizado_em_ms' => 'integer',
            'excluido_em' => 'datetime',
            'atualizado_em' => 'datetime',
        ];
    }

    public function usuario(): BelongsTo
    {
        return $this->belongsTo(Usuario::class, 'usuario_id');
    }
}
