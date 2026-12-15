<?php

namespace App\Ledger\Exceptions;

/** A business rule refused the operation (e.g. deleting an account with movements). */
class LedgerRejected extends LedgerException {}
