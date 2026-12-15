# ADR-0002: Reports in a Spring Boot microservice

**Status:** Extended by [ADR-0005](0005-java-accounting-core.md) · 2026-12

## Context
Report generation (trial balance, general journal, PDFs) was done inside Livewire components with an
N+1 query per account and DomPDF in the web process.

## Decision
A read-only Spring Boot service (`services/reports`) owns report calculations and PDF rendering.
Laravel calls it over the internal network with a shared token and renders the JSON with React.

## Consequences
* Report logic has a single owner; queries are set-based (fixed number per report).
* Heavy PDF rendering is isolated and can scale independently.
* One more service to run; Laravel degrades gracefully (friendly error) when it is down.
