<?php

namespace Tests\Feature;

use App\Models\User;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class AuthTest extends TestCase
{
    public function test_guests_are_redirected_to_login(): void
    {
        $this->get('/')->assertRedirect('/dashboard');
        $this->get('/dashboard')->assertRedirect(route('login'));
    }

    public function test_login_page_renders(): void
    {
        $this->get(route('login'))->assertOk()->assertInertia(fn (Assert $page) => $page->component('Auth/Login'));
    }

    public function test_user_can_log_in_and_session_is_regenerated(): void
    {
        $user = User::factory()->create();
        $before = session()->getId();

        $this->post(route('login'), ['email' => $user->email, 'password' => 'password'])
            ->assertRedirect(route('dashboard'));

        $this->assertAuthenticatedAs($user);
        $this->assertNotSame($before, session()->getId());
    }

    public function test_wrong_password_is_rejected(): void
    {
        $user = User::factory()->create();

        $this->post(route('login'), ['email' => $user->email, 'password' => 'nope'])->assertSessionHasErrors('email');
        $this->assertGuest();
    }

    public function test_login_is_rate_limited_after_five_failures(): void
    {
        $this->freezeTime();
        $user = User::factory()->create();

        foreach (range(1, 5) as $_) {
            $this->post(route('login'), ['email' => $user->email, 'password' => 'nope']);
        }

        $this->post(route('login'), ['email' => $user->email, 'password' => 'password'])
            ->assertSessionHasErrors(['email' => 'Demasiados intentos. Intenta de nuevo en 60 segundos.']);
        $this->assertGuest();
    }

    public function test_registration_persists_all_profile_fields_with_default_role(): void
    {
        $this->post(route('register'), [
            'name' => 'Ana', 'ap1' => 'López', 'ap2' => 'Ruiz', 'email' => 'ana@example.com',
            'curp' => 'LORA900101MDFPZN09', 'sexo' => '2',
            'password' => 'secret-pass', 'password_confirmation' => 'secret-pass',
        ])->assertRedirect(route('login'));

        $this->assertDatabaseHas('users', [
            'email' => 'ana@example.com', 'ap1' => 'López', 'ap2' => 'Ruiz',
            'curp' => 'LORA900101MDFPZN09', 'sexo' => 2, 'id_rol' => 2,
        ]);
    }

    public function test_registration_cannot_escalate_role(): void
    {
        $this->post(route('register'), [
            'name' => 'Eve', 'ap1' => 'X', 'ap2' => 'Y', 'email' => 'eve@example.com', 'sexo' => '1',
            'password' => 'secret-pass', 'password_confirmation' => 'secret-pass', 'id_rol' => 1,
        ]);

        $this->assertDatabaseHas('users', ['email' => 'eve@example.com', 'id_rol' => 2]);
    }

    public function test_user_can_log_out(): void
    {
        $this->signIn();

        $this->post(route('logout'))->assertRedirect(route('login'));
        $this->assertGuest();
    }
}
