<?php

namespace Tests;

use App\Models\User;
use Database\Seeders\RoleSeeder;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Foundation\Testing\TestCase as BaseTestCase;
use Tests\Support\FakesLedger;

abstract class TestCase extends BaseTestCase
{
    use FakesLedger, RefreshDatabase;

    /** Roles must exist: users.id_rol has a FK with default 2 ("User"). */
    protected bool $seed = true;

    protected string $seeder = RoleSeeder::class;

    protected function signIn(): User
    {
        $user = User::factory()->create();
        $this->actingAs($user);

        return $user;
    }
}
