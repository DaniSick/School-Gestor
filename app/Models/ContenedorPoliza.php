<?php

namespace App\Models;

use App\Support\Money;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Attributes\Table;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

#[Fillable([
    'empresa_id',
    'tipo_poliza_id',
    'descripcion',
    'fecha',
    'total_cargos',
    'total_abonos',
    'finalizado',
])]
#[Table(name: 'contenedores_polizas')]
class ContenedorPoliza extends Model
{
    use HasFactory;

    protected $casts = [
        'fecha' => 'date',
        'finalizado' => 'boolean',
    ];

    public function empresa()
    {
        return $this->belongsTo(Empresa::class);
    }

    public function tipoPoliza()
    {
        return $this->belongsTo(TipoPoliza::class);
    }

    public function lineasPolizas()
    {
        return $this->hasMany(LineaPoliza::class, 'contenedor_poliza_id');
    }

    public function estanTotalesBalanceados(): bool
    {
        return Money::toCents($this->total_cargos) === Money::toCents($this->total_abonos);
    }
}
