<?php

namespace App\Http\Requests;

use Carbon\CarbonImmutable;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Validator;

class ReporteRequest extends FormRequest
{
    /** Both ends included; same limit as the accounting core. */
    private const MAX_DAYS = 366;

    public function rules(): array
    {
        return [
            'desde' => ['required', 'date_format:Y-m-d'],
            'hasta' => ['required', 'date_format:Y-m-d', 'after_or_equal:desde'],
            'incluirSinMovimientos' => ['sometimes', 'boolean'],
        ];
    }

    public function after(): array
    {
        return [
            function (Validator $validator) {
                if ($validator->errors()->isNotEmpty()) {
                    return;
                }
                $days = CarbonImmutable::parse($this->desde())->diffInDays(CarbonImmutable::parse($this->hasta())) + 1;
                if ($days > self::MAX_DAYS) {
                    $validator->errors()->add('hasta', 'El periodo no puede ser mayor a un año.');
                }
            },
        ];
    }

    public function desde(): string
    {
        return $this->string('desde')->value();
    }

    public function hasta(): string
    {
        return $this->string('hasta')->value();
    }

    public function incluirSinMovimientos(): bool
    {
        return $this->boolean('incluirSinMovimientos');
    }
}
