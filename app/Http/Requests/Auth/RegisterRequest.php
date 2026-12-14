<?php

namespace App\Http\Requests\Auth;

use Illuminate\Foundation\Http\FormRequest;
use Illuminate\Validation\Rules\Password;

class RegisterRequest extends FormRequest
{
    public function rules(): array
    {
        return [
            'name' => ['required', 'string', 'max:255'],
            'ap1' => ['required', 'string', 'max:255'],
            'ap2' => ['required', 'string', 'max:255'],
            'email' => ['required', 'string', 'lowercase', 'email', 'max:255', 'unique:users,email'],
            'curp' => ['nullable', 'string', 'regex:/^[A-Z0-9]{18}$/', 'unique:users,curp'],
            'sexo' => ['required', 'in:1,2'],
            'password' => ['required', 'confirmed', Password::min(8)],
        ];
    }
}
