# Supabase

Database migrations, seed data, and Row Level Security for KawaAI.

Refer to **Section 11** and **Appendix C** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf).

## Layout

```
supabase/
├── migrations/     Versioned SQL migrations (schema, RLS, triggers, storage policies)
└── seed/           Idempotent disease, symptom, and treatment catalogue seeds
```

## Workflow

```bash
supabase login
supabase link --project-ref <project-ref>
supabase db push
```

- Never edit the production schema from the dashboard. Every change is a migration committed here.
- Migrations are forward-only; add a new file rather than editing an applied one.
- Seed data is safe to re-run (`on conflict do update`).
- Knowledge content starts as `verified = false` until an agronomist signs it off.

## Security

- RLS is enabled on every user table. Test policies with two real accounts before merging.
- The Android app uses the publishable anon key only.
- The `service_role` key is stored exclusively in backend secrets.
- The `leaf-images` bucket is private; object paths are scoped to `auth.uid()`.

## Projects

Use separate Supabase projects for development, staging, and production. Never point a local build at production.
