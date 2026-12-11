<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class RelatoComunidadeResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'id' => $this->id,
            'cidade_uf' => $this->cidade_uf,
            'bairro_ou_rua' => $this->bairro_ou_rua,
            'texto_normalizado' => $this->texto_normalizado,
            'nivel_risco' => (int) $this->nivel_risco,
            'total_relatos' => (int) $this->total_relatos,
            'status_verificacao' => $this->status_verificacao,
            'atualizado_em' => $this->atualizado_em?->toIso8601String(),
        ];
    }
}
