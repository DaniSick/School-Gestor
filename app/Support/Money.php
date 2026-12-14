<?php

namespace App\Support;

/**
 * Money arithmetic in integer cents, so balances never drift through float rounding.
 */
final class Money
{
    public static function toCents(string|int|float|null $amount): int
    {
        if ($amount === null || $amount === '') {
            return 0;
        }

        // Parse decimal strings exactly ("1234.5" -> 123450) instead of going through float.
        if (is_string($amount) && preg_match('/^\s*(-)?(\d+)(?:\.(\d{1,2})\d*)?\s*$/', $amount, $m)) {
            $cents = ((int) $m[2]) * 100 + (int) str_pad($m[3] ?? '0', 2, '0');

            return $m[1] === '-' ? -$cents : $cents;
        }

        return (int) round(((float) $amount) * 100);
    }

    public static function fromCents(int $cents): string
    {
        $sign = $cents < 0 ? '-' : '';
        $cents = abs($cents);

        return sprintf('%s%d.%02d', $sign, intdiv($cents, 100), $cents % 100);
    }
}
