<?php

namespace App\Http\Requests\Api;

use Illuminate\Foundation\Http\FormRequest;

class AtualizarPerfilRequest extends FormRequest
{
    public function authorize(): bool
    {
        return true;
    }

    public function rules(): array
    {
        return [
            'nome' => ['sometimes', 'required', 'string', 'min:2', 'max:120'],
            'cidade_uf_padrao' => ['nullable', 'string', 'max:100'],
            'senha_atual' => ['required_with:nova_senha', 'string'],
            'nova_senha' => ['nullable', 'string', 'min:6', 'max:100'],
        ];
    }
}
