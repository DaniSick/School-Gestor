<?php

namespace App\Ledger\Exceptions;

use RuntimeException;

/** Any failure of an accounting operation. The message is safe to show to the user. */
abstract class LedgerException extends RuntimeException {}
