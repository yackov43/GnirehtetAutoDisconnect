# Security policy

## Supported version

Security fixes are currently applied to the latest commit on the default branch.

## Reporting a vulnerability

Please do not publish exploitable details in a public issue. Contact the maintainer through the private contact options available on the [@yackov43 GitHub profile](https://github.com/yackov43), or use GitHub's private vulnerability-reporting feature if it is enabled for this repository.

Include:

- affected component and version/commit;
- Android and Windows versions;
- reproduction steps;
- expected and actual behavior; and
- a minimal proof of concept when safe.

Do not include real access tokens, personal device identifiers, unrelated logs, or private network data.

## Trust model

The Android companion uses a foreground service and several elevated capabilities provisioned through ADB. In particular, `WRITE_SECURE_SETTINGS` is a protected Android permission. Install only builds produced from source you trust.

The Windows launcher:

- controls ADB and Gnirehtet processes;
- installs APKs from this project and the official Gnirehtet package;
- grants Android permissions and AppOps;
- writes state and diagnostic files under `GNIREHTET_HOME`; and
- does not intentionally transmit telemetry or credentials.

The public repository does not include the third-party Gnirehtet binaries. Obtain them from the official Genymobile project and verify release hashes where available.
