<?php

namespace App\Http\Requests;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;
use Illuminate\Validation\Validator;

class CuentaRequest extends FormRequest
{
    public function rules(): array
    {
        $empresa = $this->route('empresa');
        $cuenta = $this->route('cuenta');

        return [
            // Account numbers are unique per company (matches the DB composite index).
            'numero' => ['required', 'string', 'max:30', Rule::unique('cuentas', 'numero')
                ->where('empresa_id', $empresa->id)
                ->ignore($cuenta?->id)],
            'nombre' => ['required', 'string', 'max:255'],
            'tipo' => ['required', Rule::in(['acumulativa', 'detalle'])],
            // A parent must belong to the same company and be a summary account.
            'parent_id' => ['bail', 'nullable', 'integer', Rule::exists('cuentas', 'id')
                ->where('empresa_id', $empresa->id)
                ->where('tipo', 'acumulativa')],
        ];
    }

    public function after(): array
    {
        return [
            function (Validator $validator) {
                $cuenta = $this->route('cuenta');
                $parentId = $this->integer('parent_id') ?: null;

                if (! $cuenta || ! $parentId) {
                    return;
                }

                if ($parentId === $cuenta->id || in_array($parentId, $cuenta->descendantIds(), true)) {
                    $validator->errors()->add('parent_id', 'Una cuenta no puede depender de sí misma ni de sus subcuentas.');
                }
            },
        ];
    }
}
