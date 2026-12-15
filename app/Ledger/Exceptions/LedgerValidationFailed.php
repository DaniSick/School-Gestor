<?php

namespace App\Ledger\Exceptions;

/** The submitted data is invalid. Field keys match the form fields ("lineas.0.cargo"). */
class LedgerValidationFailed extends LedgerException
{
    /** @param array<string, list<string>> $fields */
    public function __construct(string $message, public readonly array $fields)
    {
        parent::__construct($message);
    }
}
