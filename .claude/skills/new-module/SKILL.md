---
name: new-module
description: Scaffold a new Spring Modulith application module (catalog, staff, salon, scheduling, booking, notification, reporting, identity) in appointment-api with the project's package layout. Use when a feature needs a module that does not exist yet.
---

# Create a module

Module names and responsibilities are fixed in `docs/architecture/modules.md`. Do not invent a new module without first updating that file and agreeing it with the user.

Base path: `appointment-api/src/main/java/com/salon/appointment_api/<module>/`

Create:

```
<module>/
├── package-info.java      # @org.springframework.modulith.ApplicationModule(displayName = "...")
├── <Module>Service.java   # public API (only if there is something to expose yet)
├── internal/              # entities, repositories, helpers: not visible to other modules
└── web/                   # REST controllers (only if the module has endpoints)
```

`package-info.java` template:

```java
@org.springframework.modulith.ApplicationModule(
    displayName = "<Display Name>",
    allowedDependencies = { /* from docs/architecture/modules.md, e.g. "salon", "catalog" */ }
)
package com.salon.appointment_api.<module>;
```

Rules:
- Declare `allowedDependencies` to match the dependency graph in `docs/architecture/modules.md`, so `ModularityTests` enforces it.
- Include `"shared"` in `allowedDependencies` when the module throws API errors (it is an open module, but an explicit list must still name it).
- Aggregate roots carry `salonId`.
- Add a test package `src/test/java/com/salon/appointment_api/<module>/`.
- Run `./gradlew test --tests '*ModularityTests*'` and make sure it passes.
- Do not create empty placeholder classes; add types only when a feature needs them.
