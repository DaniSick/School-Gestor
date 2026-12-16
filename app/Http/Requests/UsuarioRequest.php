<?php

namespace App\Http\Requests;

use App\Access\SystemRole;
use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rule;
use Illuminate\Validation\Rules\Password;
use Illuminate\Validation\Validator;

/** A user as the super admin creates or edits it. The password is optional when editing. */
class UsuarioRequest extends FormRequest
{
    public function rules(): array
    {
        $usuario = $this->route('usuario');

        return [
            'name' => ['required', 'string', 'max:255'],
            'ap1' => ['required', 'string', 'max:255'],
            'ap2' => ['nullable', 'string', 'max:255'],
            'email' => ['required', 'string', 'lowercase', 'email', 'max:255', Rule::unique('users', 'email')->ignore($usuario)],
            'password' => [$usuario ? 'nullable' : 'required', 'confirmed', Password::min(8)],
            'super_admin' => ['required', 'boolean'],
            'activo' => ['required', 'boolean'],
        ];
    }

    /** Nobody locks themselves out by mistake. */
    public function after(): array
    {
        return [
            function (Validator $validator) {
                if ((int) $this->route('usuario') !== $this->user()->id) {
                    return;
                }
                if (! $this->boolean('super_admin')) {
                    $validator->errors()->add('super_admin', 'No puedes quitarte a ti mismo el rol de súper admin.');
                }
                if (! $this->boolean('activo')) {
                    $validator->errors()->add('activo', 'No puedes desactivar tu propia cuenta.');
                }
            },
        ];
    }

    /** Columns to store. */
    public function attributesToSave(): array
    {
        return [
            ...$this->safe()->only(['name', 'ap1', 'email']),
            'ap2' => $this->input('ap2') ?? '',
            'id_rol' => $this->boolean('super_admin') ? SystemRole::SuperAdmin : SystemRole::User,
            'activo' => $this->boolean('activo'),
            ...($this->filled('password') ? ['password' => $this->input('password')] : []),
        ];
    }
}
