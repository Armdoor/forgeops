# Week 3: Authentication, Organizations, and RBAC

## Goal

Turn the service catalog into a multi-organization application where every protected operation is scoped to the authenticated user's organization and role.

## Data model

```text
User 1 --- * Membership * --- 1 Organization 1 --- * Service
```

- A user can belong to multiple organizations.
- A membership belongs to exactly one user and one organization.
- The membership role is `OWNER`, `ADMIN`, `ENGINEER`, or `VIEWER`.
- The role is never stored on `UserEntity`.
- The same service slug can exist in two organizations, but only once within one organization.

### Tables

The V2 migration creates:

- `users`
- `organizations`
- `memberships`
- `organization_id` on `services`

The migration also moves existing services to the seeded development organization.

Seeded development identity:

```text
Email: dev@forgeops.local
Organization: Development
Slug: development
Role: OWNER
```

## Development authentication

This implementation uses signed development JWTs. It is a learning-friendly authentication mechanism and does not claim to be production password or identity-provider management.

Sign-in flow:

```text
POST /api/auth/login
  -> find user by email
  -> find organization by slug
  -> find matching membership
  -> sign JWT with user, organization, email, and role
  -> return token and organization context
```

Example request:

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"dev@forgeops.local","organizationSlug":"development"}'
```

Use the returned token:

```bash
Authorization: Bearer <token>
```

## JWT verification

`JwtAuthenticationFilter` verifies the JWT signature and expiration on every request. It then loads the membership again from PostgreSQL using:

```text
user ID + organization ID
```

This database lookup is intentional. Removing a membership or changing a role takes effect without waiting for an old token to expire.

The filter creates a `JwtPrincipal` containing:

- `userId`
- `organizationId`
- `email`
- `role`

Spring Security exposes the role as `ROLE_OWNER`, `ROLE_ADMIN`, `ROLE_ENGINEER`, or `ROLE_VIEWER`.

## Authorization

The service create endpoint allows:

- `OWNER`
- `ADMIN`
- `ENGINEER`

It denies:

- `VIEWER`

Reads are available to every valid membership role.

The organization ID does not come from a user-provided request field. It comes from the verified JWT membership principal. The repository also adds the organization ID to service lookups:

```text
find services by organization ID
find service ID and organization ID
```

This provides two layers of tenant isolation:

1. Spring authorization checks the membership role.
2. JPA repository queries include the organization ID.

## HTTP behavior

- `401 Unauthorized`: no valid bearer token or invalid sign-in.
- `403 Forbidden`: authenticated, but the role cannot perform the operation.
- `404 Not Found`: service ID is absent or belongs to another organization.
- `409 Conflict`: duplicate slug or another database uniqueness conflict.

Cross-tenant IDs must not leak service existence: a user in Organization B gets `404` for a service owned by Organization A.

## Frontend behavior

The frontend stores development authentication values in `localStorage`:

- `forgeops_token`
- `forgeops_user_email`
- `forgeops_organization_id`
- `forgeops_organization_slug`
- `forgeops_role`

The API client automatically adds `Authorization: Bearer <token>` to service requests.

The UI provides:

- a signed-out sign-in state
- sign-in at `/login`
- current organization and role
- sign-out
- hidden or disabled mutation controls for `VIEWER`
- separate API status handling for `401` and `403`

CORS is explicitly limited to `http://localhost:3000` and does not use wildcard origins.

## Verification

Start Docker Desktop and PostgreSQL:

```bash
cd app/infra/local
docker compose up -d postgres
docker compose ps
```

Start the API:

```bash
cd app/apps/api
./mvnw spring-boot:run
```

Sign in:

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"dev@forgeops.local","organizationSlug":"development"}' \
  | jq -r '.token')
```

List organizations:

```bash
curl -i http://localhost:8080/api/auth/organizations \
  -H "Authorization: Bearer $TOKEN"
```

List services:

```bash
curl -i http://localhost:8080/api/services \
  -H "Authorization: Bearer $TOKEN"
```

Create a service:

```bash
curl -i -X POST http://localhost:8080/api/services \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "name":"Payments API",
    "slug":"payments-api",
    "description":"Payment processing",
    "environment":"development",
    "status":"active"
  }'
```

Test unauthenticated access:

```bash
curl -i http://localhost:8080/api/services
```

Expected status: `401`.

Run API tests:

```bash
cd app/apps/api
./mvnw test
```

Run frontend validation:

```bash
cd app/apps/web
npm run lint
npm run build
npm run dev
```

Open:

```text
http://localhost:3000/login
http://localhost:3000
```
