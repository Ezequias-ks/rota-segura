<?php

namespace App\Http\Resources;

use Illuminate\Http\Request;
use Illuminate\Http\Resources\Json\JsonResource;

class ConfiguracaoVeiculoResource extends JsonResource
{
    public function toArray(Request $request): array
    {
        return [
            'preco_combustivel_centavos' => (int) $this->preco_combustivel_centavos,
            'consumo_km_por_litro' => (float) $this->consumo_km_por_litro,
            'minimo_liquido_por_km_centavos' => (int) $this->minimo_liquido_por_km_centavos,
            'minimo_liquido_por_hora_centavos' => (int) $this->minimo_liquido_por_hora_centavos,
            'atualizado_em_ms' => (int) $this->atualizado_em_ms,
        ];
    }
}
