---
name: backend-integration
description: Guides REST API integration, authentication, data mapping, network error handling, and synchronization in Yucca. Use when implementing or modifying backend communication.
---

# Backend Integration

Use for API calls, authentication integration, remote data mapping, pagination or synchronization; not UI-only work. Any agent with the required tools can use this procedure.

1. Identify the authoritative method, endpoint, parameters, body, responses, authentication, status codes, errors and pagination as applicable. Never invent missing contract details; clarify blockers.
2. Inspect the relevant client, serialization, DTOs, repository and authentication mechanisms. Define request, mapping and data flow using existing boundaries rather than creating all possible layers.
3. Implement success, empty and malformed responses, connection and timeout failures, and relevant authentication, authorization, validation and server errors. Preserve existing contracts and deployed-backend compatibility; protect secrets.
4. For pagination, handle final/empty pages, duplicates and failure without losing existing results. Only if offline synchronization is required, define the source of truth, pending operations, triggers, retries, conflicts, duplicate prevention and state.
5. Test request parameters and body, response mapping, relevant failures and authentication; build the affected module when possible. Report required backend changes and whether a live endpoint was actually tested. Seek security or architecture expertise when relevant.