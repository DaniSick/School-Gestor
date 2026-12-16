<?php

namespace App\Models;

use App\Access\CompanyRole;
use Illuminate\Database\Eloquent\Attributes\Fillable;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Eloquent\Relations\BelongsTo;

/** Role of a user in a company. The company itself lives in the accounting core. */
#[Fillable(['empresa_id', 'user_id', 'rol'])]
class Acceso extends Model
{
    protected $table = 'empresa_usuario';

    public function user(): BelongsTo
    {
        return $this->belongsTo(User::class);
    }

    protected function casts(): array
    {
        return ['empresa_id' => 'integer', 'user_id' => 'integer', 'rol' => CompanyRole::class];
    }
}
