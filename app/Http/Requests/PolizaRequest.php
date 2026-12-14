<?php

namespace App\Http\Requests;

use App\Support\Money;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;
use Illuminate\Validation\Validator;

class PolizaRequest extends FormRequest
{
    private const MAX_AMOUNT = '9999999999999.99'; // decimal(15,2)

    public function rules(): array
    {
        $empresaId = $this->route('empresa')->id;

        return [
            'tipo_poliza_id' => ['bail', 'required', 'integer', Rule::exists('tipos_polizas', 'id')->where('empresa_id', $empresaId)],
            'descripcion' => ['required', 'string', 'max:255'],
            'fecha' => ['required', 'date'],
            'lineas' => ['required', 'array', 'min:2', 'max:500'],
            // Only detail accounts of this company can receive movements.
            'lineas.*.cuenta_id' => ['bail', 'required', 'integer', Rule::exists('cuentas', 'id')
                ->where('empresa_id', $empresaId)
                ->where('tipo', 'detalle')],
            'lineas.*.descripcion' => ['nullable', 'string', 'max:500'],
            'lineas.*.cargo' => ['required', 'numeric', 'decimal:0,2', 'min:0', 'max:'.self::MAX_AMOUNT],
            'lineas.*.abono' => ['required', 'numeric', 'decimal:0,2', 'min:0', 'max:'.self::MAX_AMOUNT],
        ];
    }

    public function messages(): array
    {
        return [
            'tipo_poliza_id.required' => 'Debe seleccionar un tipo de póliza.',
            'lineas.min' => 'Una póliza necesita al menos dos líneas (cargo y abono).',
            'lineas.*.cuenta_id.exists' => 'La cuenta debe ser de detalle y pertenecer a la empresa.',
        ];
    }

    public function after(): array
    {
        return [
            function (Validator $validator) {
                if ($validator->errors()->isNotEmpty()) {
                    return;
                }

                $cargos = 0;
                $abonos = 0;
                foreach ($this->input('lineas', []) as $i => $linea) {
                    $cargo = Money::toCents($linea['cargo'] ?? 0);
                    $abono = Money::toCents($linea['abono'] ?? 0);

                    // Double-entry: each line is either a debit or a credit, never both or neither.
                    if (($cargo > 0) === ($abono > 0)) {
                        $validator->errors()->add("lineas.$i.cargo", 'Cada línea debe tener cargo o abono, no ambos.');
                    }
                    $cargos += $cargo;
                    $abonos += $abono;
                }

                if ($cargos !== $abonos) {
                    $validator->errors()->add('lineas', 'Los totales de cargos y abonos deben ser iguales.');
                }
            },
        ];
    }
}
