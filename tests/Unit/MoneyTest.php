<?php

namespace Tests\Unit;

use App\Support\Money;
use PHPUnit\Framework\Attributes\DataProvider;
use PHPUnit\Framework\TestCase;

class MoneyTest extends TestCase
{
    #[DataProvider('amounts')]
    public function test_converts_amounts_to_cents(string|int|float|null $amount, int $cents): void
    {
        $this->assertSame($cents, Money::toCents($amount));
    }

    public static function amounts(): array
    {
        return [
            'integer string' => ['10', 1000],
            'one decimal' => ['10.5', 1050],
            'negative below one' => ['-0.5', -50],
            'float that is not exact in binary' => [1.15, 115],
            'largest decimal(15,2)' => ['9999999999999.99', 999999999999999],
            'null' => [null, 0],
            'empty string' => ['', 0],
        ];
    }

    public function test_formats_cents_with_two_decimals(): void
    {
        $this->assertSame('0.05', Money::fromCents(5));
        $this->assertSame('-12.30', Money::fromCents(-1230));
        $this->assertSame('9999999999999.99', Money::fromCents(999999999999999));
    }
}
