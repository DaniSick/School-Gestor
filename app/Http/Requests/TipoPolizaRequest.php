<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

class TipoPolizaRequest extends FormRequest
{
    public function rules(): array
    {
        return [
            'tipo' => ['required', 'string', 'max:20', Rule::unique('tipos_polizas', 'tipo')
                ->where('empresa_id', $this->route('empresa')->id)
                ->ignore($this->route('tipoPoliza')?->id)],
            'descripcion' => ['nullable', 'string', 'max:255'],
        ];
    }
}
