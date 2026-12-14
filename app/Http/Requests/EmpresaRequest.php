<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;

class EmpresaRequest extends FormRequest
{
    public function rules(): array
    {
        $empresaId = $this->route('empresa')?->id;

        return [
            'nombre' => ['required', 'string', 'max:255', Rule::unique('empresas', 'nombre')->ignore($empresaId)],
            'razon_social' => ['required', 'string', 'max:255'],
            // Mexican RFC: 12 chars (legal entity) or 13 (individual).
            'rfc' => ['required', 'string', 'regex:/^[A-ZÑ&]{3,4}\d{6}[A-Z0-9]{2,3}$/i', Rule::unique('empresas', 'rfc')->ignore($empresaId)],
            'direccion' => ['required', 'string', 'max:255'],
            'telefono' => ['required', 'string', 'max:30'],
            'email' => ['required', 'email', 'max:255'],
            'representante_legal' => ['required', 'string', 'max:255'],
            'fecha_creacion' => ['required', 'date'],
            'estatus' => ['boolean'],
        ];
    }

    protected function prepareForValidation(): void
    {
        if ($this->has('rfc')) {
            $this->merge(['rfc' => strtoupper(trim((string) $this->input('rfc')))]);
        }
    }
}
