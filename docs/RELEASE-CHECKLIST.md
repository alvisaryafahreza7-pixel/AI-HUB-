# Release checklist

A release is ready only when every required item is verified. A successful debug build alone is not a release sign-off.

## Version and compatibility
- [ ] Version name and version code are set intentionally.
- [ ] Minimum SDK and target SDK are documented and validated.
- [ ] Install and launch tested on Android 12 (API 31).
- [ ] Upgrade behavior and app-data retention tested.

## App identity
- [ ] Approved AI HUB logo is present in launcher icon resources.
- [ ] Adaptive launcher icon and legacy fallback render correctly.
- [ ] Splash screen uses the approved identity.
- [ ] App name and package ID are correct.

## Quality
- [ ] Unit tests pass.
- [ ] Android lint passes.
- [ ] Debug APK builds.
- [ ] Release APK builds.
- [ ] Release APK signature is verified.
- [ ] Critical flows are smoke-tested on a real device.
- [ ] Known limitations and permissions are documented.

## Signing and distribution
- [ ] A durable signing key is configured outside the repository.
- [ ] Signing secrets are stored in protected CI secrets, never in Git.
- [ ] Backup and recovery plan for signing material exists.
- [ ] GitHub Release notes describe actual shipped functionality.
- [ ] APK artifact is downloadable and its checksum is published.

Do not publish a production release while required checks remain unchecked.
