# ADR 0001: Modular monolith

**Status:** accepted

**Context:** five developers, six months, one deployable needed, modules must call each other easily.

**Decision:** one Spring Boot app and one database, feature modules under `com.ummm.devN.<module>`, cross-module access only through `api` packages and events, enforced by ArchUnit.

**Consequences:** simple deployment and plain Java calls; boundaries kept by discipline and a build test; modules can later be split into services because they already communicate through interfaces and events.
