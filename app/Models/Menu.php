<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Factories\HasFactory;
use Illuminate\Database\Eloquent\Model;

#[Fillable(['nombre', 'parent_id', 'ruta'])]
class Menu extends Model
{
    use HasFactory;

    public function children()
    {
        return $this->hasMany(Menu::class, 'parent_id');
    }
}
