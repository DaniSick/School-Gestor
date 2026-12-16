<?php

namespace Tests;

use App\Access\CompanyRole;
use App\Access\SystemRole;
use App\Models\Acceso;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Foundation\Testing\TestCase as BaseTestCase;
use Tests\Support\FakesLedger;

/** Nothing is seeded: the migrations alone must leave an installation where people can register. */
abstract class TestCase extends BaseTestCase
{
    use FakesLedger, RefreshDatabase;

    /** Signs in a user with a role in company 1, or without any access (null). */
    protected function signIn(?CompanyRole $role = CompanyRole::Propietario): User
    {
        $user = User::factory()->create();
        if ($role) {
            $this->grant($user, $role);
        }
        $this->actingAs($user);

        return $user;
    }

    protected function signInSuperAdmin(): User
    {
        $user = User::factory()->create(['id_rol' => SystemRole::SuperAdmin]);
        $this->actingAs($user);

        return $user;
    }

    protected function grant(User $user, CompanyRole $role, int $companyId = 1): void
    {
        Acceso::create(['empresa_id' => $companyId, 'user_id' => $user->id, 'rol' => $role]);
    }
}
