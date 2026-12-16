import { Input } from '@/components/atoms';
import { FormField, OptionSelect, PasswordInput } from '@/components/molecules';
import { AuthForm } from '@/components/organisms';
import { useAuthForm } from '@/hooks/useAuthForm';
import { routes } from '@/lib/routes';

const sexos = [
    { value: '1', label: 'Masculino' },
    { value: '2', label: 'Femenino' },
];

export default function Register() {
    const { data, errors, processing, set, bind, submit } = useAuthForm(
        { name: '', ap1: '', ap2: '', email: '', curp: '', sexo: '1', password: '', password_confirmation: '' },
        {
            action: routes.register(),
            secrets: ['password', 'password_confirmation'],
            transform: (values) => ({ ...values, curp: values.curp.toUpperCase() || null }),
        },
    );

    return (
        <AuthForm
            title="Crear cuenta"
            subtitle="Regístrate para empezar a llevar la contabilidad de tus empresas."
            submitLabel="Registrarme"
            processing={processing}
            onSubmit={submit}
            alternate={{ question: '¿Ya tienes cuenta?', label: 'Inicia sesión', href: routes.login() }}
        >
            <FormField label="Nombre(s)" error={errors.name} className="sm:col-span-2">
                <Input autoComplete="given-name" autoFocus required {...bind('name')} />
            </FormField>
            <FormField label="Primer apellido" error={errors.ap1}>
                <Input required {...bind('ap1')} />
            </FormField>
            <FormField label="Segundo apellido" error={errors.ap2}>
                <Input required {...bind('ap2')} />
            </FormField>
            <FormField label="Correo electrónico" error={errors.email} className="sm:col-span-2">
                <Input type="email" autoComplete="email" required {...bind('email')} />
            </FormField>
            <FormField label="CURP (opcional)" error={errors.curp}>
                <Input maxLength={18} className="uppercase" {...bind('curp')} />
            </FormField>
            <FormField label="Sexo" error={errors.sexo}>
                <OptionSelect options={sexos} value={data.sexo} onChange={(value) => set('sexo', value)} />
            </FormField>
            <FormField label="Contraseña" hint="Mínimo 8 caracteres." error={errors.password}>
                <PasswordInput autoComplete="new-password" required {...bind('password')} />
            </FormField>
            <FormField label="Confirmar contraseña" error={errors.password_confirmation}>
                <PasswordInput autoComplete="new-password" required {...bind('password_confirmation')} />
            </FormField>
        </AuthForm>
    );
}
