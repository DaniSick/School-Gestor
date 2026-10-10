@extends('layouts.app')

@section('content')
<div class="relative min-h-screen">
    <!-- Botón omnipresente para cerrar sesión -->
    <form method="POST" action="{{ route('logout') }}" class="absolute top-4 right-4 z-50">
        @csrf
        <button type="submit" class="bg-white text-black px-4 py-2 rounded-full hover:bg-red-600 hover:text-white transition-colors flex items-center gap-2">
            <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M3 12h13m0 0l-4-4m4 4l-4 4m5-9V5a2 2 0 00-2-2H7a2 2 0 00-2 2v14a2 2 0 002 2h9a2 2 0 002-2v-2" />
            </svg>
        </button>
    </form>

    <div class="flex flex-col items-center justify-center min-h-screen">
        <div class="text-center">
            <h1 class="text-4xl font-bold text-gray-800">Bienvenido al Sistema de Contabilidad</h1>
            <h2 class="text-2xl font-semibold text-blue-600 mt-2">EXTRA-COUNT</h2>
        </div>
    </div>
</div>
@endsection
