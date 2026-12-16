<?php

namespace Tests\Feature;

use App\Access\SystemRole;
use App\Models\User;
use Illuminate\Support\Facades\Hash;
use Inertia\Testing\AssertableInertia as Assert;
use Tests\TestCase;

class UsuarioTest extends TestCase
{
    private function form(array $changes = []): array
    {
        return $changes + ['name' => 'Ana', 'ap1' => 'López', 'ap2' => '', 'email' => 'ana@example.com', 'super_admin' => false, 'activo' => true];
    }

    public function test_only_super_admins_manage_users(): void
    {
        $user = $this->signIn();

        $this->get('/usuarios')->assertForbidden();
        $this->get('/usuarios/create')->assertForbidden();
        $this->post('/usuarios', $this->form())->assertForbidden();
        $this->get("/usuarios/{$user->id}/edit")->assertForbidden();
        $this->put("/usuarios/{$user->id}", $this->form(['super_admin' => true]))->assertForbidden();
        $this->assertFalse($user->fresh()->isSuperAdmin());
    }

    public function test_search_ignores_case_and_wildcards(): void
    {
        $this->signInSuperAdmin();
        User::factory()->create(['name' => 'Zacarías', 'email' => 'zac@example.com']);

        $this->get('/usuarios?buscar=ZACAR')->assertInertia(fn (Assert $page) => $page
            ->component('Usuarios/Index')->has('usuarios.data', 1)->where('usuarios.data.0.email', 'zac@example.com')
            ->where('usuarios.data.0.empresas', 0)->missing('usuarios.data.0.password'));
        $this->get('/usuarios?buscar=%25')->assertInertia(fn (Assert $page) => $page->has('usuarios.data', 0));
    }

    public function test_create_and_edit(): void
    {
        $this->signInSuperAdmin();

        $this->post('/usuarios', $this->form())->assertSessionHasErrors('password');
        $this->post('/usuarios', $this->form(['password' => 'secret-pass', 'password_confirmation' => 'secret-pass']))->assertRedirect(route('usuarios.index'));
        $ana = User::firstWhere('email', 'ana@example.com');
        $this->assertTrue(Hash::check('secret-pass', $ana->password));

        $this->get("/usuarios/{$ana->id}/edit")->assertInertia(fn (Assert $page) => $page->where('usuario.superAdmin', false));
        $this->put("/usuarios/{$ana->id}", $this->form(['name' => 'Anabel', 'super_admin' => true]))->assertSessionHasNoErrors();
        $ana->refresh();
        $this->assertSame('Anabel', $ana->name);
        $this->assertSame(SystemRole::SuperAdmin, $ana->id_rol);
        $this->assertTrue(Hash::check('secret-pass', $ana->password), 'An empty password keeps the current one.');
    }

    public function test_super_admin_cannot_lock_themselves_out(): void
    {
        $admin = $this->signInSuperAdmin();

        $this->put("/usuarios/{$admin->id}", $this->form(['super_admin' => false, 'activo' => false]))->assertSessionHasErrors(['super_admin', 'activo']);
        $this->assertTrue($admin->fresh()->isSuperAdmin());
    }

    public function test_changing_your_own_password_keeps_the_session(): void
    {
        $admin = User::factory()->create(['id_rol' => SystemRole::SuperAdmin]);
        $this->post('/login', ['email' => $admin->email, 'password' => 'password']);
        $this->get('/usuarios')->assertOk();

        $this->put("/usuarios/{$admin->id}", $this->form(['super_admin' => true, 'password' => 'changed-pass', 'password_confirmation' => 'changed-pass']))
            ->assertSessionHas('success');
        $this->app['auth']->forgetGuards();
        $this->get('/usuarios')->assertOk();
    }

    public function test_the_last_active_super_admin_cannot_be_demoted_by_a_stale_session(): void
    {
        $stale = $this->signInSuperAdmin(); // still a super admin in memory, as when both requests arrive together
        $last = User::factory()->create(['id_rol' => SystemRole::SuperAdmin]);
        User::whereKey($stale->id)->update(['id_rol' => SystemRole::User]);

        $this->put("/usuarios/{$last->id}", $this->form())->assertSessionHasErrors('super_admin');
        $this->put("/usuarios/{$last->id}", $this->form(['super_admin' => true, 'activo' => false]))->assertSessionHasErrors('super_admin');
        $this->assertTrue($last->fresh()->isSuperAdmin());
    }

    public function test_deactivated_user_is_signed_out_and_cannot_return(): void
    {
        $user = User::factory()->create();
        $this->post('/login', ['email' => $user->email, 'password' => 'password'])->assertRedirect(route('dashboard'));
        $this->get('/dashboard')->assertOk();

        User::whereKey($user->id)->update(['activo' => false]);
        $this->app['auth']->forgetGuards();
        $this->get('/dashboard')->assertRedirect(route('login'));
        $this->assertGuest();
        $this->post('/login', ['email' => $user->email, 'password' => 'password'])->assertSessionHasErrors('email');
    }

    public function test_a_new_password_ends_open_sessions(): void
    {
        $user = User::factory()->create(['remember_token' => 'old']);
        $this->post('/login', ['email' => $user->email, 'password' => 'password']);
        $this->get('/dashboard')->assertOk();

        User::whereKey($user->id)->update(['password' => Hash::make('changed-pass')]);
        $this->app['auth']->forgetGuards();
        $this->get('/dashboard')->assertRedirect(route('login'));
    }

    public function test_changing_the_password_or_deactivating_rotates_the_remember_token(): void
    {
        $this->signInSuperAdmin();
        $user = User::factory()->create(['remember_token' => 'old']);

        $this->put("/usuarios/{$user->id}", $this->form(['password' => 'changed-pass', 'password_confirmation' => 'changed-pass']));
        $this->assertNotSame('old', $token = $user->fresh()->remember_token);
        $this->put("/usuarios/{$user->id}", $this->form(['activo' => false]));
        $this->assertNotSame($token, $user->fresh()->remember_token);
    }

    public function test_command_promotes_the_first_super_admin(): void
    {
        $user = User::factory()->create(['activo' => false]);

        $this->artisan('users:super-admin', ['email' => 'nobody@example.com'])->assertFailed();
        $this->artisan('users:super-admin', ['email' => $user->email])->assertSuccessful();

        $this->assertTrue($user->fresh()->isSuperAdmin());
        $this->assertTrue($user->fresh()->activo);
    }
}
