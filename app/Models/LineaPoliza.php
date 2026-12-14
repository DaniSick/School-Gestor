<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Table;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

#[Fillable([
    'contenedor_poliza_id',
    'cuenta_id',
    'descripcion',
    'cargo',
    'abono',
])]
#[Table(name: 'lineas_polizas')]
class LineaPoliza extends Model
{
    use HasFactory;

    public function contenedorPoliza()
    {
        return $this->belongsTo(ContenedorPoliza::class, 'contenedor_poliza_id');
    }

    public function cuenta()
    {
        return $this->belongsTo(Cuenta::class);
    }
}
