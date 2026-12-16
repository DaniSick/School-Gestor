<?php

namespace App\Access;

/** What a person may do inside one company. */
enum CompanyRole: string
{
    case Propietario = 'propietario';
    case Contador = 'contador';
    case Consulta = 'consulta';

    public function allows(CompanyPermission $permission): bool
    {
        return match ($permission) {
            CompanyPermission::View => true,
            CompanyPermission::KeepBooks => $this !== self::Consulta,
            CompanyPermission::Manage => $this === self::Propietario,
        };
    }
}
