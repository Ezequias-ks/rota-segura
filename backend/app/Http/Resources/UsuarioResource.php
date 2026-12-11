<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class UsuarioResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'nome' => $this->nome,
            'email' => $this->email,
            'cidade_uf_padrao' => $this->cidade_uf_padrao,
            'status_plano' => $this->status_plano,
            'plano_pro_ativo' => $this->planoProValido(),
            'plano_expira_em' => $this->plano_expira_em?->toIso8601String(),
            'criado_em' => $this->criado_em?->toIso8601String(),
        ];
    }
}
