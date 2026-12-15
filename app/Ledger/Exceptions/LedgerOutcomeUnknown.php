<?php

namespace App\Ledger\Exceptions;

use Throwable;

/**
 * A write was sent but no usable answer came back, so it may or may not have been saved.
 * Telling the user to simply try again could make them post an entry twice.
 */
class LedgerOutcomeUnknown extends LedgerException
{
    public function __construct(?Throwable $previous = null)
    {
        parent::__construct('No pudimos confirmar si la operación se guardó. Revisa la lista antes de volver a intentarlo.', previous: $previous);
    }
}
