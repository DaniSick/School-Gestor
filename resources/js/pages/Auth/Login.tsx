import { Input } from '@/components/atoms';
import { CheckboxField, FormField, PasswordInput } from '@/components/molecules';
import { AuthForm } from '@/components/organisms';
import { useAuthForm } from '@/hooks/useAuthForm';
import { routes } from '@/lib/routes';

export default function Login() {
    const { data, errors, processing, set, bind, submit } = useAuthForm(
        { email: '', password: '', remember: false },
        { action: routes.login(), secrets: ['password'] },
    );

    return (
        <AuthForm
            title="Iniciar sesión"
            subtitle="Entra para continuar con la contabilidad de tus empresas."
            submitLabel="Entrar"
            processing={processing}
            onSubmit={submit}
            alternate={{ question: '¿No tienes cuenta?', label: 'Regístrate', href: routes.register() }}
        >
            <FormField label="Correo electrónico" error={errors.email} className="sm:col-span-2">
                <Input type="email" autoComplete="username" autoFocus required {...bind('email')} />
            </FormField>
            <FormField label="Contraseña" error={errors.password} className="sm:col-span-2">
                <PasswordInput autoComplete="current-password" required {...bind('password')} />
            </FormField>
            <div className="sm:col-span-2">
                <CheckboxField label="Recordarme" checked={data.remember} onChange={(checked) => set('remember', checked)} />
            </div>
        </AuthForm>
    );
}
