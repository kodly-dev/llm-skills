---
name: java-sixsprints-libs
description: >-
  Index and guidance for SixSprints Java libraries (mongo-core GenericCrudService,
  auth-service, cloud storage, notifications, JSON transform). Use when building or
  modifying Java APIs with SixSprints, GenericCrudService, entity hooks, auth hooks,
  JWT/AuthUtil, CloudStorage, notifications, Retrofit/ApiFactory, CRUD use cases,
  custom validators, schedulers, or schema-driven Java code generation.
---

# Java SixSprints Libs

Read the relevant skill file below before implementing. Prefer the API reference for method discovery, then the detailed operation guides for signatures, exceptions, and examples.

## Skills index

### CRUD & data access

- [GenericCrudService API reference](generic-crud-service-api-reference.md) — method index for domain CRUD services
- [Create operations](create-operations.md) — `insertOne`, `bulkInsert`
- [Read operations](read-operations-basic.md) — find/filter by id, slug, criteria
- [Update operations](update-operations.md) — full update, patch, upsert, bulk patch
- [Delete operations](delete-operations.md) — hard delete by id, slug, criteria

### Entities, validation & errors

- [Entity hooks](entity-hooks.md) — Pre/Post insert/update and EnhanceEntity hooks
- [Custom entity validation](custom-entity-validation-guide.md) — complex validators beyond Bean Validation
- [Exception handling and i18n](exception-handling-and-i18n.md) — BaseException, error keys, messages.properties
- [Schema fields in Java code generation](schema-fields-in-java-code-generation.md) — SchemaFieldDto/SchemaDto rules and common errors

### Auth

- [Authentication hooks](authentication-hooks.md) — PreRegister, PostRegister, PostLogin
- [Extending authentication with custom checks](extending-authentication-with-custom-checks.md) — AuthInterceptor `checkCustomAttributes`
- [JWT token management](jwt-token-management.md) — AuthUtil create/decode tokens
- [Access current logged-in user](access-current-logged-in-user.md) — UserAuditing helpers

### Use cases & APIs

- [CRUD API generation guidelines](crud-api-generation-guidelines.md) — standard entity CRUD package layout
- [Custom use case implementation](custom-use-case-implementation-guide.md) — non-CRUD use case structure (controller/DTO/service/mapper)
- [Scheduled tasks](scheduled-tasks-guide.md) — Spring scheduled task pattern

### Integrations

- [File & image upload service](file-upload-service.md) — multipart upload controllers with CloudStorage
- [Google Cloud Storage and AWS S3](google-cloud-storage-and-aws-s3-service.md) — CloudStorage upload/download/presign
- [Notification service](notification-service.md) — sendMessage and Handlebars templates
- [3rd party API calling](3rd-party-api-calling.md) — ApiFactory, Retrofit, Jolt JSON transform
