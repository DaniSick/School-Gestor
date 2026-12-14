<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

#[Fillable(['empresa_id', 'parent_id', 'numero', 'nombre', 'tipo', 'haber', 'cargo'])]
class Cuenta extends Model
{
    use HasFactory;

    public function empresa()
    {
        return $this->belongsTo(Empresa::class);
    }

    public function parent()
    {
        return $this->belongsTo(Cuenta::class, 'parent_id');
    }

    public function children()
    {
        return $this->hasMany(Cuenta::class, 'parent_id');
    }

    public function lineasPolizas()
    {
        return $this->hasMany(LineaPoliza::class);
    }

    /**
     * IDs of every sub-account below this one (any depth), resolved with a single query.
     *
     * @return list<int>
     */
    public function descendantIds(): array
    {
        $parents = static::query()->where('empresa_id', $this->empresa_id)->pluck('parent_id', 'id');

        $ids = [];
        $queue = [$this->id];
        while ($queue) {
            $current = array_shift($queue);
            foreach ($parents as $id => $parentId) {
                if ($parentId === $current) {
                    $ids[] = $id;
                    $queue[] = $id;
                }
            }
        }

        return $ids;
    }
}
