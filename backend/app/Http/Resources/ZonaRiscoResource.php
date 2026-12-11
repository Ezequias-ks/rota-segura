<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class ZonaRiscoResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'uuid_zona_local' => $this->uuid_zona_local,
            'termo_ou_nome' => $this->termo_ou_nome,
            'texto_normalizado' => $this->texto_normalizado,
            'tipo_correspondencia' => $this->tipo_correspondencia,
            'nivel_risco' => $this->nivel_risco,
            'cidade_uf' => $this->cidade_uf,
            'ativo' => (bool) $this->ativo,
            'atualizado_em_ms' => (int) $this->atualizado_em_ms,
            'excluida' => $this->excluido_em !== null,
        ];
    }
}
