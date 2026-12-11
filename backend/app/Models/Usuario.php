<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Relations\HasMany;
use Illuminate\Database\Eloquent\Relations\HasOne;
use Illuminate\Foundation\Auth\User as Authenticatable;
use Illuminate\Notifications\Notifiable;
use Laravel\Sanctum\HasApiTokens;

class Usuario extends Authenticatable
{
    use HasApiTokens, Notifiable;

    public const CREATED_AT = 'criado_em';
    public const UPDATED_AT = 'atualizado_em';

    public const PLANO_GRATUITO = 'GRATUITO';
    public const PLANO_PRO_ATIVO = 'PRO_ATIVO';
    public const PLANO_EXPIRADO = 'EXPIRADO';

    public const PAPEL_MOTORISTA = 'MOTORISTA';
    public const PAPEL_ADMIN = 'ADMIN';

    protected $table = 'usuarios';

    protected $fillable = [
        'nome',
        'email',
        'senha_hash',
        'cidade_uf_padrao',
        'papel',
        'status_plano',
        'plano_expira_em',
    ];

    protected $hidden = [
        'senha_hash',
        'remember_token',
    ];

    protected function casts(): array
    {
        return [
            'plano_expira_em' => 'datetime',
            'criado_em' => 'datetime',
            'atualizado_em' => 'datetime',
        ];
    }

    public function getAuthPasswordName(): string
    {
        return 'senha_hash';
    }

    public function getAuthPassword(): string
    {
        return $this->senha_hash;
    }

    public function ehAdmin(): bool
    {
        return $this->papel === self::PAPEL_ADMIN;
    }

    public function planoProValido(): bool
    {
        if ($this->status_plano !== self::PLANO_PRO_ATIVO) {
            return false;
        }

        if ($this->plano_expira_em === null) {
            return true;
        }

        return $this->plano_expira_em->isFuture();
    }

    public function zonasRisco(): HasMany
    {
        return $this->hasMany(ZonaRiscoUsuarioSinc::class, 'usuario_id');
    }

    public function configuracaoVeiculo(): HasOne
    {
        return $this->hasOne(ConfiguracaoVeiculoSinc::class, 'usuario_id');
    }

    public function relatosComunidade(): HasMany
    {
        return $this->hasMany(RelatoRiscoComunidade::class, 'usuario_id');
    }
}
