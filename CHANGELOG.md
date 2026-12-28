# Changelog

## [Unreleased]

## [0.1.6] - 2026-12-27

- Upgraded the Paygate Spring Boot starter and LNbits modules to 0.1.9, which includes the 0.1.8 fixes for GHSA-rfqx-3xg8-9gqf, and Spring Boot to 4.1.4. Removed the explicit Tomcat pin; Spring Boot now manages Tomcat 11.0.30.
- MPP credentials issued before this release are rejected until they expire (at most 24 hours), so affected clients must request a new challenge and pay again. Request paths containing dot segments, empty segments, or `;` parameters now receive `400`.
- Startup now fails if `PAYGATE_ENABLED` is not exactly `true` or `false` (any case), or if the MPP challenge-binding secret is a single repeated byte.
- Disabled automatic HTTP retries for target fetches, so a target's `429`/`503` and `Retry-After` can no longer stall a report. A transient target failure is now reported on the first attempt.
- Stopped downloading target response bodies once `REFERENCE_MAX_BODY_BYTES` is reached; the remainder was previously read and discarded.
- Corrected the version in the OpenAPI document, which still reported 0.1.4 in the 0.1.5 release.

## [0.1.5] - 2026-09-24

- Upgraded the Paygate Spring Boot starter and LNbits modules to 0.1.7, Spring Boot to 4.0.8, and Tomcat to 11.0.25 for upstream dependency security updates (Boot 4.0.8's BOM still selects Tomcat 11.0.24).

## [0.1.4] - 2026-08-23

- Upgraded the Paygate Spring Boot starter and LNbits modules to 0.1.6.

## [0.1.3] - 2026-08-17

- Upgraded both Paygate modules to 0.1.5 and Spring Boot to 4.0.7.
- Declared the 8 KiB protected-request limit and IPv6 `/64` rate-limit grouping as configurable environment-backed security bounds.
- Expanded configuration, payment-flow, and container smoke coverage for security-bound overrides, invalid-bound rejection, exact raw-query binding, hardened Paygate failure headers, in-memory test keys, and a complete paid retry with receipt verification.
- Documented the v0.1.5 credential migration, stable-key requirements, and security-sensitive rollback behavior.

## [0.1.2] - 2026-07-16

- Added a public root discovery endpoint for the live Agent Trust service.
- Updated public documentation with the live service flow and release link.

## [0.1.1] - 2026-07-15

- Fixed production startup by giving the non-root runtime user a writable home and persisting Paygate macaroon root keys on an encrypted Fly volume.
- Excluded the CI-created Trivy cache from Docker contexts and made the Fly deploy context and configuration explicit.

## [0.1.0] - 2026-07-15

- Added signed trust reports, LNbits payment enforcement, public verification, bounded outbound checks, and rate limits.
- Added production validation, deterministic non-root containers, Fly deployment safety, tagged releases, and Breez paid verification.
- Added protected dependency review and repeatable, non-deploying Fly production-secret staging.

[Unreleased]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.6...HEAD
[0.1.6]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.5...v0.1.6
[0.1.5]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.4...v0.1.5
[0.1.4]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.3...v0.1.4
[0.1.3]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.2...v0.1.3
[0.1.2]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/greenharborlabs/paygate-agent-trust/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/greenharborlabs/paygate-agent-trust/releases/tag/v0.1.0
