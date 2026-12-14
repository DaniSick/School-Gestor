<?php

namespace Database\Factories;

use App\Models\Empresa;
use Illuminate\Database\Eloquent\Factories\Factory;

/** @extends Factory<Empresa> */
class EmpresaFactory extends Factory
{
    protected $model = Empresa::class;

    public function definition(): array
    {
        return [
            'nombre' => fake()->unique()->company(),
            'razon_social' => fake()->company().' S.A. de C.V.',
            'rfc' => strtoupper(fake()->unique()->bothify('???######??#')),
            'direccion' => fake()->address(),
            'telefono' => fake()->numerify('55########'),
            'email' => fake()->companyEmail(),
            'representante_legal' => fake()->name(),
            'fecha_creacion' => fake()->date(),
            'estatus' => true,
        ];
    }
}
