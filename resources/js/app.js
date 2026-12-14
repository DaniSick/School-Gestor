import './bootstrap';
import 'phosphor-icons';

// phosphor-icons v1 exposes icons as CSS classes (ph-*), not as JS exports.
const setIcon = (container, name) => {
    if (!container) return;
    container.innerHTML = `<i class="ph-${name} text-2xl text-gray-500"></i>`;
};

window.togglePasswordVisibility = (inputId) => {
    const input = document.getElementById(inputId);
    const icon = document.getElementById(`${inputId}-icon`);
    const show = input.type === 'password';

    input.type = show ? 'text' : 'password';
    setIcon(icon, show ? 'eye-slash' : 'eye');
};

document.addEventListener('DOMContentLoaded', () => {
    setIcon(document.getElementById('login-password-icon'), 'eye');
    setIcon(document.getElementById('register-password-icon'), 'eye');
});
