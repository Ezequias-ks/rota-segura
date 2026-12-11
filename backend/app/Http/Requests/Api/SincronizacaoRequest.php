<?php

namespace App\Http\Requests\Api;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

class SincronizacaoRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'configuracao_veiculo' => ['nullable', 'array'],
            'configuracao_veiculo.preco_combustivel_centavos' => ['required_with:configuracao_veiculo', 'integer', 'min:0', 'max:50000'],
            'configuracao_veiculo.consumo_km_por_litro' => ['required_with:configuracao_veiculo', 'numeric', 'min:1', 'max:100'],
            'configuracao_veiculo.minimo_liquido_por_km_centavos' => ['required_with:configuracao_veiculo', 'integer', 'min:0', 'max:50000'],
            'configuracao_veiculo.minimo_liquido_por_hora_centavos' => ['required_with:configuracao_veiculo', 'integer', 'min:0', 'max:500000'],
            'configuracao_veiculo.atualizado_em_ms' => ['nullable', 'integer', 'min:0'],

            'zonas_risco' => ['nullable', 'array', 'max:500'],
            'zonas_risco.*.uuid_zona_local' => ['required', 'string', 'max:64'],
            'zonas_risco.*.termo_ou_nome' => ['required', 'string', 'min:2', 'max:160'],
            'zonas_risco.*.tipo_correspondencia' => ['required', Rule::in(['RUA_EXATA', 'BAIRRO', 'PALAVRA_CHAVE'])],
            'zonas_risco.*.nivel_risco' => ['required', 'integer', 'in:1,2'],
            'zonas_risco.*.cidade_uf' => ['nullable', 'string', 'max:100'],
            'zonas_risco.*.ativo' => ['required', 'boolean'],
            'zonas_risco.*.atualizado_em_ms' => ['required', 'integer', 'min:0'],
            'zonas_risco.*.excluida' => ['nullable', 'boolean'],
        ];
    }
}
