<?php

namespace App\Http\Requests\Api;

use Illuminate\Foundation\Http\FormRequest;

class RelatoComunidadeRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'cidade_uf' => ['required', 'string', 'min:3', 'max:100'],
            'bairro_ou_rua' => ['required', 'string', 'min:3', 'max:160'],
            'nivel_risco' => ['nullable', 'integer', 'in:1,2'],
        ];
    }
}
