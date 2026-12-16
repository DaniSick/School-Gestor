<?php

namespace App\Console\Commands;

use App\Access\SystemRole;
use App\Models\User;
use Illuminate\Console\Attributes\Description;
use Illuminate\Console\Attributes\Signature;
use Illuminate\Console\Command;
use Illuminate\Support\Str;

#[Signature('users:super-admin {email : Email of a registered user}')]
#[Description('Make a registered user a super admin, e.g. the first one of an installation')]
class PromoteSuperAdmin extends Command
{
    public function handle(): int
    {
        $user = User::where('email', Str::lower($this->argument('email')))->first();
        if (! $user) {
            $this->error('No user has that email. Register it first.');

            return self::FAILURE;
        }

        $user->forceFill(['id_rol' => SystemRole::SuperAdmin, 'activo' => true])->save();
        $this->info("{$user->email} is now a super admin.");

        return self::SUCCESS;
    }
}
