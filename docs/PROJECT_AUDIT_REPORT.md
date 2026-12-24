# Horse Transportation: audit and work in progress

Audit snapshot: 2026-12-24, branch `fe/ho-thanh-dat-horse-transport` based on main `c798abe`. This is an incomplete audit, not a production readiness certificate. Uncommitted work from earlier turns is retained.

## Overview

The repository is a monorepo with a React 18 / TypeScript / Vite frontend, a Java 21 / Spring Boot 3.5.6 REST backend, SQL Server and Flyway migrations. Backend modules include authentication, horses, fleet, routes, trips, tracking, requests, quotations, payments, claims, compliance and documents. JWT and method-level role checks protect APIs; individual services implement ownership checks. The frontend stores the access token in localStorage. File uploads are stored on the server filesystem with metadata in SQL Server.

## Module assessment

| Module | Status | Evidence and remaining work |
| --- | --- | --- |
| Frontend | Partial | Existing screens and API client; full regression suite not yet verified on this worktree. |
| Backend | Partial | REST services and role checks exist. Individual integration paths and exception cases require further audit. |
| Database | Partial | SQL Server Flyway migrations V1–V5 exist; local work adds V6–V7. New migrations have not been applied or tested on SQL Server. |
| Map | Partial | Leaflet 1.9.4, OSM tiles and OSRM routing; straight-line fallback is explicitly labelled. No production routing SLA or geocoding integration established. |
| Route | Partial | Route CRUD, ordered stop CRUD, stop types, coordinates and map exist; no verified automatic rest-stop suggestion or round-trip itinerary. |
| Pricing | Partial | Existing estimate uses configurable pricing rates and distance fallback, including demo assumptions. Local work adds an interactive explicit-leg calculator, but it does not persist or issue a quote. |
| Horse | Partial | CRUD, height, weight and stall suggestion exist. Local work adds dimensions and manually selected size; photo support still missing. |
| Booking | Partial | Requests and trips exist; assignment checks number of horses and schedule overlap. It does not yet prove weight/dimension compliance or allocate multiple vehicles. |
| Compensation | Partial | Claim assessment, approval and simulated settlement exist. Recipient bank information is not implemented; no real funds transfer is performed. |

## Current implementation changes

- Horse body dimensions and manually selected size category across migration, API, entity and frontend.
- Vehicle payload and compartment dimensions across migration, API, entity and frontend. These fields are not yet used to assert safety.
- An authenticated, role-restricted `/api/quotes/journey-estimate` endpoint and route-detail form for explicitly entered legs. It totals each leg's distance times unit price, rest and border costs. The result is an unsaved estimate; it does not query an actual rate table or produce a final quote.
- No files deleted. Changes are uncommitted and require review.

## Data provenance and external sources

- REAL/EXTERNAL: OSM public tiles and OSRM demo routing can return actual map and routing data, subject to network access, coverage and provider terms. The UI draws a clearly labelled straight-line fallback on routing failure. Individual route responses were not verified during this audit.
- DEMO/ASSUMPTION: `DistanceEstimator` includes country-pair fallback distances and a default 800 km; estimates also assume 500 km/day and seven quarantine days. These are not verified actual measurements or official prices.
- CONFIG: pricing rates are database records managed by users; their accuracy and origin are not independently established.
- OSM tile policy: https://operations.osmfoundation.org/policies/tiles/ . OSRM demo policy and availability: https://github.com/Project-OSRM/osrm-backend/issues/4773 . GraphHopper access and credits: https://www.graphhopper.com/pricing/ . Google Maps billing: https://developers.google.com/maps/billing-and-pricing/pricing . Mapbox billing: https://www.mapbox.com/pricing . Reviewed 2026-12-24. Public demo services require their respective policies to be followed; no production SLA is assumed.

## Validation performed

| Check | Input | Expected | Actual |
| --- | --- | --- | --- |
| HorseOwnershipTest | Existing test data, H2/mocks | Six tests pass | PASS 6/6 after horse dimensions and size changes. |
| JourneyCostCalculatorTest | Two explicit legs with distance, per-km rate, rest and border costs; missing cost | Correct total; missing input rejected | PASS 2/2. No external data or API integration exercised. |
| Backend full suite | H2 test profile, current local source | All tests pass | PASS 149/149, 2026-12-24. Does not execute SQL Server migrations. |
| Frontend full suite | Current local source, Vitest maxWorkers=2 | All tests pass | FAIL/INCOMPLETE: dashboard/notifications and planning failures observed; runner did not finish and was interrupted. |
| Route leg tests | Mock OSRM responses, including separate return direction | Correct order and independent return | PASS 3/3; no live routing provider was exercised. |
| Frontend production build | Current local source | TypeScript and Vite build succeed | PASS after the route estimate form was added. |
| SQL Server migration | V6/V7 | Migrations apply to target schema | NOT RUN. No authorized disposable SQL Server database/backup verified. |
| End-to-end booking | Browser, database and real services | Complete journey persists | NOT RUN. |

## Security and outstanding risks

Authorization uses stateless JWT and method checks; a complete authorization review has not been completed. Browser localStorage increases exposure if XSS exists. Public authentication rate limiting has not been established. The new estimate endpoint is role-restricted but has not had an integration authorization test. Recipient bank information should not be stored or exposed until access controls, masking, retention and operational requirements are established. File upload code performs type and size checks, but photo functionality does not yet exist. No production deployment, real payment or destructive database operation was performed.

## Remaining work

Real multi-image horse upload and access control; safe vehicle allocation and assignment checks; actual routing per segment and rest-stop suggestions; persisted route and pricing data with explicit provenance, separate outbound/return legs and approved rates; quote workflow integration; protected compensation bank details; full backend/frontend regression and browser E2E against an authorized disposable SQL Server database; backup/recovery and deployment documentation; independent verification of public service limits and applicability. Do not claim these are complete or safe for actual transport until assessed and tested.
