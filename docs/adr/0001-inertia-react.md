# ADR-0001: Inertia + React for the UI

**Status:** Accepted · 2026-12

## Context
The UI was 17 Livewire components and Blade views with duplicated markup and Alpine loaded from a CDN.
The goal is a React frontend with reusable components.

## Decision
Use Inertia.js 3 with React 19 + TypeScript, organized with atomic design. Laravel keeps routing,
session authentication and validation.

## Consequences
* One deployable app, no public REST API to secure, no CORS, no token storage in the browser.
* Server-side validation errors map directly to form fields (`useForm().errors`).
* A future mobile client would need a separate API.
