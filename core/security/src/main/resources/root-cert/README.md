# Development Test Root CA

These artifacts are for local development and automated testing only. They are not a production trust anchor, and the private key must never be used for a production certificate authority.

The test CA files are packaged only as debug assets under `src/debug/assets/root-cert/`. Keeping the key out of `src/main` prevents it from entering release APKs. The release library build also sets `TEST_ISSUER_ENABLED=false`; `LocalCertificateIssuer` additionally requires a debuggable application.

The test CA private key is intentionally separate from every device identity key. Never copy it to Android Keystore or use it as a device key. Anyone who obtains this development key can issue certificates trusted by debug builds that contain the corresponding root certificate.

For production enrollment, replace the local test issuer with a remotely operated CA. Never embed a production CA private key in an Android application.
