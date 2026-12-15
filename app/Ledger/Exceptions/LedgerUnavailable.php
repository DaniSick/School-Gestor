<?php

namespace App\Ledger\Exceptions;

use Throwable;

/** The accounting core could not be reached, failed, or answered something unusable. */
class LedgerUnavailable extends LedgerException
{
    public function __construct(?Throwable $previous = null)
    {
        parent::__construct('El servicio de contabilidad no está disponible. Intenta de nuevo en unos minutos.', previous: $previous);
    }
}
