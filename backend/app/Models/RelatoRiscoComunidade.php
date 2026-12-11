<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

class RelatoRiscoComunidade extends Model
{
    public const CREATED_AT = null;
    public const UPDATED_AT = 'atualizado_em';

    public const STATUS_PENDENTE = 'PENDENTE';
    public const STATUS_VERIFICADO = 'VERIFICADO';
    public const STATUS_REJEITADO = 'REJEITADO';

    protected $table = 'relatos_risco_comunidade';

    protected $fillable = [
        'usuario_id',
        'cidade_uf',
        'bairro_ou_rua',
        'texto_normalizado',
        'nivel_risco',
        'total_relatos',
        'status_verificacao',
    ];

    protected function casts(): array
    {
        return [
            'nivel_risco' => 'integer',
            'total_relatos' => 'integer',
            'atualizado_em' => 'datetime',
        ];
    }

    public function autor(): BelongsTo
    {
        return $this->belongsTo(Usuario::class, 'usuario_id');
    }
}
