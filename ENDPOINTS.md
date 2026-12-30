# API Endpoint Documentation

Dokumentasi endpoint untuk project `spring_learn`.

## Base URL

```
http://localhost:8080
```

> Port default Spring Boot adalah `8080`. Jika diubah via `server.port`, sesuaikan base URL.

## Authentication

Project ini menggunakan **JWT (JSON Web Token)** dengan skema **Bearer Token**.

- Endpoint publik (tidak memerlukan token):
  - `POST /api/auth/register`
  - `POST /api/auth/login`
  - `POST /api/auth/login/encrypted`
  - `POST /api/auth/refresh`
  - `GET /api/keys/public`
- Semua endpoint lain memerlukan header:

```
Authorization: Bearer <access_token>
```

### Token

| Token | Keterangan |
|---|---|
| `accessToken` | Digunakan untuk mengakses endpoint terproteksi. Expiration default: **15 menit** (`900000 ms`). |
| `refreshToken` | Digunakan untuk memperbarui `accessToken`. Expiration default: **7 hari** (`604800000 ms`). |

> Nilai expiration dapat dikonfigurasi melalui environment variable `JWT_ACCESS_EXPIRATION_MS` dan `JWT_REFRESH_EXPIRATION_MS`.

---

## Endpoints

### 1. Register User

Mendaftarkan user baru dan langsung mendapatkan token.

- **Method:** `POST`
- **Path:** `/api/auth/register`
- **Auth:** Tidak diperlukan (public)
- **Content-Type:** `application/json`

#### Request Body

```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "password123",
  "dateOfBirth": "1990-01-01",
  "fcmToken": "optional-fcm-token",
  "gender": "MALE"
}
```

| Field | Type | Required | Validasi |
|---|---|---|---|
| `name` | string | Ya | 2–100 karakter |
| `email` | string | Ya | Format email valid |
| `password` | string | Ya | 8–72 karakter |
| `dateOfBirth` | string (ISO date) | Ya | Harus di masa lalu |
| `fcmToken` | string | Tidak | Token FCM opsional |
| `gender` | string | Tidak | `MALE`, `FEMALE`, atau `OTHER` |

#### Response

- **Status:** `201 Created`

```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "eyJhbGciOi...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "John Doe",
    "email": "john@example.com",
    "dateOfBirth": "1990-01-01",
    "fcmToken": "optional-fcm-token",
    "gender": "MALE",
    "phoneNumber": null,
    "occupation": null,
    "address": null
  }
}
```

#### Error Responses

| Status | Kondisi |
|---|---|
| `400 Bad Request` | Validasi request gagal (field tidak valid) |
| `409 Conflict` | Email sudah terdaftar |

---

### 2. Login

Login dengan email dan password untuk mendapatkan token.

- **Method:** `POST`
- **Path:** `/api/auth/login`
- **Auth:** Tidak diperlukan (public)
- **Content-Type:** `application/json`

#### Request Body

```json
{
  "email": "john@example.com",
  "password": "password123"
}
```

| Field | Type | Required | Validasi |
|---|---|---|---|
| `email` | string | Ya | Format email valid |
| `password` | string | Ya | Tidak boleh kosong |

#### Response

- **Status:** `200 OK`

Response body sama dengan endpoint **Register**.

#### Error Responses

| Status | Kondisi |
|---|---|
| `400 Bad Request` | Validasi request gagal |
| `401 Unauthorized` | Email/password salah atau user tidak ditemukan |
| `429 Too Many Requests` | Terlalu banyak percobaan login gagal (max 5 per jam per email+IP) |

---

### 3. Encrypted Login

Login dengan payload terenkripsi (RSA-OAEP + AES-256-GCM). Digunakan oleh mobile app untuk mengirim kredensial secara aman.

- **Method:** `POST`
- **Path:** `/api/auth/login/encrypted`
- **Auth:** Tidak diperlukan (public)
- **Content-Type:** `application/json`

> Lihat [`docs/secure-payload-decryptor.md`](docs/secure-payload-decryptor.md) untuk detail lengkap enkripsi payload.

#### Request Body

```json
{
  "encrypted_key": "<base64 RSA-OAEP encrypted session key>",
  "nonce": "<base64 12-byte nonce>",
  "ciphertext": "<base64 AES-GCM ciphertext + tag>"
}
```

| Field | Type | Required | Keterangan |
|---|---|---|---|
| `encrypted_key` | string (base64) | Ya | Session key AES-256 dienkripsi dengan RSA-OAEP public key server |
| `nonce` | string (base64) | Ya | 12-byte nonce untuk AES-GCM |
| `ciphertext` | string (base64) | Ya | AES-256-GCM ciphertext + 16-byte auth tag |

#### Response

- **Status:** `200 OK`

Response body sama dengan endpoint **Login**.

#### Error Responses

| Status | Kondisi |
|---|---|
| `400 Bad Request` | Gagal decrypt payload (key salah, payload malformed, ciphertext corrupt) |
| `401 Unauthorized` | Decrypt berhasil tapi email/password salah |
| `429 Too Many Requests` | Terlalu banyak percobaan login gagal |

---

### 4. Get Public Key

Mengambil RSA public key server untuk enkripsi payload login.

- **Method:** `GET`
- **Path:** `/api/keys/public`
- **Auth:** Tidak diperlukan (public)

#### Response

- **Status:** `200 OK`

```json
{
  "public_key": "-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA...\n-----END PUBLIC KEY-----\n"
}
```

> Public key di-derive otomatis dari private key yang dikonfigurasi di server. Mobile app dapat memanggil endpoint ini atau embed public key langsung di app.

---

### 5. Refresh Token

Memperbarui `accessToken` menggunakan `refreshToken`.

- **Method:** `POST`
- **Path:** `/api/auth/refresh`
- **Auth:** Tidak diperlukan (public)
- **Content-Type:** `application/json`

#### Request Body

```json
{
  "refreshToken": "eyJhbGciOi..."
}
```

| Field | Type | Required | Validasi |
|---|---|---|---|
| `refreshToken` | string | Ya | Tidak boleh kosong |

#### Response

- **Status:** `200 OK`

Response body sama dengan endpoint **Register** dan **Login**.

> Setiap kali refresh berhasil, `refreshToken` baru akan diterbitkan dan token lama tidak dapat digunakan lagi.

#### Error Responses

| Status | Kondisi |
|---|---|
| `400 Bad Request` | Validasi request gagal |
| `401 Unauthorized` | Refresh token malformed, revoked, atau expired |
| `404 Not Found` | User tidak ditemukan |

---

### 6. Get Profile

Mengambil data profil user yang sedang login.

- **Method:** `GET`
- **Path:** `/api/profile`
- **Auth:** Diperlukan (Bearer Token)

#### Response

- **Status:** `200 OK`

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "John Doe",
  "email": "john@example.com",
  "dateOfBirth": "1990-01-01",
  "fcmToken": "optional-fcm-token",
  "gender": "MALE",
  "phoneNumber": "+6281234567890",
  "occupation": "Software Engineer",
  "address": "Jakarta, Indonesia"
}
```

#### Error Responses

| Status | Kondisi |
|---|---|
| `401 Unauthorized` | Token tidak valid atau expired |
| `404 Not Found` | User tidak ditemukan |

---

### 7. Update Profile

Memperbarui data profil user (phone number, occupation, address).

- **Method:** `PUT`
- **Path:** `/api/profile`
- **Auth:** Diperlukan (Bearer Token)
- **Content-Type:** `application/json`

#### Request Body

```json
{
  "phoneNumber": "+6281234567890",
  "occupation": "Software Engineer",
  "address": "Jakarta, Indonesia"
}
```

| Field | Type | Required | Validasi |
|---|---|---|---|
| `phoneNumber` | string | Tidak | Max 30 karakter |
| `occupation` | string | Tidak | Max 100 karakter |
| `address` | string | Tidak | Max 500 karakter |

> Semua field opsional. Hanya field yang dikirim yang akan diupdate.

#### Response

- **Status:** `200 OK`

Response body sama dengan endpoint **Get Profile**.

#### Error Responses

| Status | Kondisi |
|---|---|
| `400 Bad Request` | Validasi request gagal |
| `401 Unauthorized` | Token tidak valid atau expired |
| `404 Not Found` | User tidak ditemukan |

---

### 8. Delete Account

Menghapus akun user secara permanen. Data user diarsipkan ke tabel `deleted_users` sebelum dihapus.

- **Method:** `DELETE`
- **Path:** `/api/profile`
- **Auth:** Diperlukan (Bearer Token)

#### Response

- **Status:** `204 No Content`

#### Error Responses

| Status | Kondisi |
|---|---|
| `401 Unauthorized` | Token tidak valid atau expired |
| `404 Not Found` | User tidak ditemukan |

---

## Error Response Format

Semua error menggunakan format JSON yang konsisten:

```json
{
  "timestamp": "2026-12-21T14:51:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "email: Invalid email format; password: Password must be between 8 and 72 characters",
  "path": null
}
```

| Field | Type | Keterangan |
|---|---|---|
| `timestamp` | string (ISO 8601) | Waktu error terjadi |
| `status` | integer | HTTP status code |
| `error` | string | Reason phrase HTTP status |
| `message` | string | Pesan error detail |
| `path` | string/null | Path request (saat ini selalu `null`) |

---

## Contoh Penggunaan (cURL)

### Register

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "name": "John Doe",
    "email": "john@example.com",
    "password": "password123",
    "dateOfBirth": "1990-01-01"
  }'
```

### Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com",
    "password": "password123"
  }'
```

### Refresh Token

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "<refresh_token_dari_login>"
  }'
```

### Encrypted Login

```bash
curl -X POST http://localhost:8080/api/auth/login/encrypted \
  -H "Content-Type: application/json" \
  -d '{
    "encrypted_key": "<base64>",
    "nonce": "<base64>",
    "ciphertext": "<base64>"
  }'
```

### Get Public Key

```bash
curl -X GET http://localhost:8080/api/keys/public
```

### Get Profile

```bash
curl -X GET http://localhost:8080/api/profile \
  -H "Authorization: Bearer <access_token>"
```

### Update Profile

```bash
curl -X PUT http://localhost:8080/api/profile \
  -H "Authorization: Bearer <access_token>" \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "+6281234567890",
    "occupation": "Software Engineer",
    "address": "Jakarta, Indonesia"
  }'
```

### Delete Account

```bash
curl -X DELETE http://localhost:8080/api/profile \
  -H "Authorization: Bearer <access_token>"
```

### Akses Endpoint Terproteksi

```bash
curl -X GET http://localhost:8080/api/protected-endpoint \
  -H "Authorization: Bearer <access_token>"
```

---

## Catatan Penting

1. **Email dinormalisasi** menjadi lowercase dan di-trim sebelum disimpan/dicari.
2. **Password** dienkripsi menggunakan **BCrypt**.
3. **Refresh token** disimpan dalam bentuk hash (SHA-256) di database, bukan plaintext.
4. **Login rate limiting** — max 5 percobaan gagal per jam per kombinasi email+IP (disimpan di Redis).
5. **Encrypted login** — payload login dapat dienkripsi dengan RSA-OAEP + AES-256-GCM. Lihat [`docs/secure-payload-decryptor.md`](docs/secure-payload-decryptor.md).
6. **Account deletion** — data user diarsipkan ke tabel `deleted_users` sebelum dihapus permanen.
7. **CSRF** dinonaktifkan karena API stateless menggunakan JWT.
8. **Session** tidak digunakan (`SessionCreationPolicy.STATELESS`).
