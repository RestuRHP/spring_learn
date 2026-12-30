# Secure Payload Decryptor — Implementation Guide

Documentation for the mobile-to-backend encrypted login payload feature in Spring Boot.

## Overview

The mobile app encrypts the login payload before sending it to the backend:

1. **Mobile generates a session key** — random AES-256 key (32 bytes), single-use per request
2. **Mobile encrypts the session key** — using RSA-OAEP (SHA-256 / MGF1-SHA256) with the server's **public key** → `encrypted_key`
3. **Mobile encrypts the payload** — AES-256-GCM with the session key + 12-byte nonce → `ciphertext` (+ 16-byte auth tag)
4. **Backend decrypts** — `SecurePayloadDecryptor` reverses the process: RSA-OAEP decrypts the session key, then AES-GCM decrypts the ciphertext

The decrypted result is a JSON plaintext parsed into `LoginRequest` and processed as a normal login.

```
Mobile                                    Backend
──────                                    ───────
plaintext JSON
  │
  ├─ AES-256-GCM(sessionKey, nonce) ──→ ciphertext
  │
  ├─ RSA-OAEP(publicKey, sessionKey) ──→ encrypted_key
  │
  └─ POST /api/auth/login/encrypted ──→ SecurePayloadDecryptor.decrypt()
                                          ├─ RSA-OAEP decrypt → sessionKey
                                          └─ AES-GCM decrypt → plaintext JSON
```

## Generate RSA Keypair

Generate a 2048-bit keypair, private key in **PKCS#8** format:

```bash
# Generate private key (PKCS#8 PEM)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out private.pem

# Extract public key (to be embedded in the mobile app)
openssl pkey -in private.pem -pubout -out public.pem
```

`private.pem` output:

```
-----BEGIN PRIVATE KEY-----
MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...
...
-----END PRIVATE KEY-----
```

> **Note:** `SecurePayloadDecryptor` also supports PKCS#1 format (`BEGIN RSA PRIVATE KEY`) and base64 DER without PEM headers.

## Environment Variable Configuration

The private key is stored in the `SECURE_PAYLOAD_PRIVATE_KEY` env var. Three formats are supported:

### Format 1 — PEM (recommended for development)

Set the env var to the full contents of `private.pem`, with newlines replaced by literal `\n`:

```bash
# macOS / Linux — produce a single line with literal \n
awk 'NF{printf "%s\\n",$0}' private.pem
```

```
SECURE_PAYLOAD_PRIVATE_KEY=-----BEGIN PRIVATE KEY-----\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...\n-----END PRIVATE KEY-----\n
```

### Format 2 — Base64 DER (recommended for Docker/.env)

```bash
openssl pkcs8 -topk8 -nocrypt -in private.pem -outform DER | base64 | tr -d '\n'
```

```
SECURE_PAYLOAD_PRIVATE_KEY=MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...
```

### Format 3 — PKCS#1 PEM

If the private key is in `BEGIN RSA PRIVATE KEY` format, use it the same way as Format 1.

### Setup in this project

**`application.properties`** (already configured):

```properties
secure-payload.private-key=${SECURE_PAYLOAD_PRIVATE_KEY:}
```

**`.env`** (for docker-compose, already gitignored):

```bash
SECURE_PAYLOAD_PRIVATE_KEY=<base64 DER or PEM with \n>
```

**`docker-compose.yml`** (already configured):

```yaml
app:
  environment:
    - SECURE_PAYLOAD_PRIVATE_KEY=${SECURE_PAYLOAD_PRIVATE_KEY}
```

After changing `.env`, recreate the container:

```bash
docker compose up -d app
```

## Endpoints

### 1. Get Public Key — `GET /api/keys/public`

No authentication required. The mobile app calls this endpoint to fetch the public key (or the public key can be embedded directly in the app).

Response:

```json
{
  "public_key": "-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...\n-----END PUBLIC KEY-----\n"
}
```

The public key is **derived automatically** from the configured private key — no need to store the public key separately on the server.

### 2. Encrypted Login — `POST /api/auth/login/encrypted`

No authentication required. The body is the encrypted payload from the mobile app.

Request:

```json
{
  "encrypted_key": "<base64 RSA-OAEP encrypted session key>",
  "nonce": "<base64 12-byte nonce>",
  "ciphertext": "<base64 AES-GCM ciphertext + tag>"
}
```

Response (same as normal login):

```json
{
  "accessToken": "eyJhbGciOiJIUzM4NCJ9...",
  "refreshToken": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { "id": "...", "email": "testing@test.id", ... }
}
```

Errors:

| Status | Cause |
|--------|-------|
| 400 | `Failed to decrypt payload` — wrong key, malformed payload, or corrupted ciphertext |
| 401 | Decryption succeeded but email/password is wrong |

## Login Payload Example

Plaintext encrypted by the mobile app (JSON string):

```json
{"email":"testing@test.id","password":"password123"}
```

After mobile encryption, the payload sent to the server:

```json
{
  "encrypted_key": "I14YDPEuEphml8p1Zqzfsx3sjvkYlaLXBW2FoajtQ6dwloVOsIvynQhaUHUNwrTqhN1upIyonELWiW4YoMGTH78yJ7XgcwKRY9WPb+VrTLqy4HdpzHBtFJh2nRMoZvFICO70jwnJ7/adQHysFgq3NpRqjihaBPqW8eGO4YGvW9DsG34ChQ1SfEJy1aWS3aVFrRNhzb282D14Nlm9/kkCMFtKkO7FiSDTodT3sunxWUzopSuIgQpvqFf9soHxxO/4/8X5zYkVxparx5EhLRB2xPKrqWNIj2XVYwKFg4iaLX6w5OqmU5n5oNCWRus2uTgjsdRmDHLQNZa4VkzF8fLZxg==",
  "nonce": "XKbkMoM9P/RSyNsV",
  "ciphertext": "yIufojOGpbnMzODj1nuyxhHLZdY/Y6XrQ4LwI7Fix3Q+dRwwA9w8d+A+S5FpcL6Ep9jfww=="
}
```

Test with curl:

```bash
curl -X POST http://localhost:8080/api/auth/login/encrypted \
  -H "Content-Type: application/json" \
  -d '{"encrypted_key":"...","nonce":"...","ciphertext":"..."}'
```

## `SecurePayloadDecryptor` Technical Details

Location: `src/main/kotlin/id/pradana/spring_learn/infrastructure/security/SecurePayloadDecryptor.kt`

### Algorithms

| Stage | Algorithm | Parameters |
|-------|-----------|------------|
| Session key encrypt (mobile) | RSA-OAEP | SHA-256, MGF1-SHA256, empty label |
| Session key decrypt (BE) | RSA-OAEP | `RSA/ECB/OAEPWithSHA-256AndMGF1Padding` |
| Payload encrypt (mobile) | AES-256-GCM | 12-byte nonce, 128-bit tag |
| Payload decrypt (BE) | AES-GCM | `AES/GCM/NoPadding`, `GCMParameterSpec(128, nonce)` |

### Fallback: ciphertext without GCM tag

Some clients (e.g. Dart `encrypt` package with `padding: null`) **strip the GCM auth tag**. `SecurePayloadDecryptor` handles this:

1. Try standard `AES/GCM/NoPadding` decryption → verifies tag
2. On `AEADBadTagException`, fall back to `AES/CTR/NoPadding` with IV `nonce || 0x00000002` (equivalent to GCM without tag verification)

> **Security note:** this fallback weakens payload integrity. For production, fix the mobile app to always include the GCM tag and remove the fallback.

### Private key parsing

`SecurePayloadDecryptor` supports 3 private key formats:

- **PKCS#8 PEM** — `BEGIN PRIVATE KEY` → `PKCS8EncodedKeySpec`
- **PKCS#1 PEM** — `BEGIN RSA PRIVATE KEY` → manual DER parsing (modulus, publicExponent, privateExponent, CRT params) → `RSAPrivateCrtKeySpec`
- **Base64 DER** — no PEM headers, assumed PKCS#8

### Public key derivation

The `publicKeyPem()` method derives the public key from the private key:

- PKCS#8 → extract modulus & exponent from `RSAPrivateCrtKey`
- PKCS#1 → already available in parsed components

Output is in X.509 PEM format (`BEGIN PUBLIC KEY`).

## Related Code Structure

| File | Role |
|------|------|
| `infrastructure/security/SecurePayloadDecryptor.kt` | Core decryption logic |
| `application/dto/EncryptedPayload.kt` | Payload DTO (`encrypted_key`, `nonce`, `ciphertext`) |
| `application/service/SecureLoginService.kt` | Secure login interface |
| `application/service/SecureLoginServiceImpl.kt` | Decrypt → parse JSON → delegate to `AuthService` |
| `presentation/controller/PublicKeyController.kt` | `GET /api/keys/public` |
| `presentation/controller/AuthController.kt` | `POST /api/auth/login/encrypted` |
| `infrastructure/security/SecurityConfig.kt` | Permits both endpoints without auth |
| `domain/exception/DomainExceptions.kt` | `PayloadDecryptionException` |
| `presentation/exception/GlobalExceptionHandler.kt` | Handler → HTTP 400 |

## Troubleshooting

| Symptom | Likely cause |
|---------|--------------|
| 400 `Failed to decrypt payload` | `SECURE_PAYLOAD_PRIVATE_KEY` empty/wrong, or payload encrypted with a different public key |
| 400 despite correct payload | Check env var loaded in container: `docker exec spring_learn_app env \| grep SECURE` |
| Public key endpoint 500 | Private key format not supported — check PEM/DER format |
| Login 401 after successful decrypt | Wrong email/password — decryption worked, credentials issue |
