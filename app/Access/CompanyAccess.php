<?php

namespace App\Access;

use App\Models\Acceso;
use App\Models\User;

/** Answers who may see which company. Always reads the database, so a revoked access stops working at once. */
class CompanyAccess
{
    /** Companies to list for this user; null means every one. @return list<int>|null */
    public function scope(User $user): ?array
    {
        return $user->isSuperAdmin() ? null : array_keys($this->roles($user));
    }

    /** Null when the user has no access to the company. */
    public function role(User $user, int $companyId): ?CompanyRole
    {
        return $user->isSuperAdmin()
            ? CompanyRole::Propietario
            : Acceso::where('user_id', $user->id)->where('empresa_id', $companyId)->first()?->rol;
    }

    /** Accesses granted explicitly, by company id. @return array<int, CompanyRole> */
    public function roles(User $user): array
    {
        return Acceso::where('user_id', $user->id)->get()->mapWithKeys(fn (Acceso $a) => [$a->empresa_id => $a->rol])->all();
    }
}
