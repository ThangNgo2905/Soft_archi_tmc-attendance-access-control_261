# Tài liệu Contract Tích hợp Backend Core (`:8080`) ↔ Frontend (`:5173`) & Edge Kiosk (`:8090`)

> **Mục đích:** Cung cấp đặc tả API chính xác để nhóm Frontend nối nhanh 2 màn hình `/my-qr` và `/attendance`, đồng thời chuẩn hóa hợp đồng Core ingestion cho Edge Kiosk (`edge-kiosk:8090`).

---

## 1. Contract cho Frontend Web Portal (`:5173`)

Backend bọc tất cả API portal trong envelope chuẩn `ApiResponse<T>`:
```json
{
  "success": true,
  "message": null,
  "data": ...
}
```
Khi có lỗi nghiệp vụ/validation (`400`, `401`, `404`, `409`, `502`), Backend trả HTTP status tương ứng cùng `{ "success": false, "message": "...", "data": null }`.

> **Lưu ý dev local:** Nếu chạy Vite (`npm run dev`), Vite đã proxy `/api` → `http://localhost:8080`. Khi chạy qua Docker Compose, Nginx trên `:5173` cũng proxy `/api/` → `backend:8080`. Do đó `VITE_API_BASE_URL` có thể để rỗng.

### 1.1. Trang `/my-qr` — Hiển thị mã QR động 30 giây (`qrcode.react`)

#### a) Lấy danh sách nhân viên để chọn người dùng demo
- **Request:** `GET /api/v1/employees`
- **Response (`200 OK`):**
```json
{
  "success": true,
  "message": null,
  "data": [
    {
      "id": "11111111-1111-1111-1111-111111111001",
      "employeeCode": "EMP001",
      "fullName": "Nguyen Van An",
      "factoryCode": "Binh Duong",
      "active": true
    }
  ]
}
```
*(Dữ liệu seed sẵn trong DB: `EMP001`, `EMP002` tại `Binh Duong`; `EMP003` tại `Long An`.)*

#### b) Lấy mã QR động đã ký HMAC-SHA256
- **Request:** `GET /api/v1/attendance/qr-token?employeeCode=EMP001`
  - Tham số `format` (tùy chọn):
    - `edge` (mặc định): sinh chuỗi `v1|...` quét được ở **cả Edge Kiosk (`:8090`) lẫn Backend `/scan`**.
    - `json`: sinh chuỗi JSON `{"employeeId", "timestamp", "nonce", "signature"}`.
- **Response (`200 OK`):**
```json
{
  "success": true,
  "message": null,
  "data": {
    "employeeCode": "EMP001",
    "fullName": "Nguyen Van An",
    "factoryCode": "Binh Duong",
    "qrPayload": "v1|EMP001|1795950000|1795950030|<nonce>|tmc-key-v1|<base64url_hmac>",
    "jsonQrPayload": "{\"employeeId\":\"EMP001\",\"timestamp\":1795950000000,\"nonce\":\"<nonce>\",\"signature\":\"<hex_hmac>\"}",
    "format": "EDGE_V1",
    "keyId": "tmc-key-v1",
    "issuedAt": "2026-11-29T10:00:00Z",
    "expiresAt": "2026-11-29T10:00:30Z",
    "ttlSeconds": 30
  }
}
```
- **Gợi ý ghép UI `/my-qr`:**
  1. Render `<QRCodeSVG value={data.qrPayload} />` bằng `qrcode.react`.
  2. Dùng `expiresAt` (hoặc `ttlSeconds = 30`) để hiển thị đồng hồ đếm ngược 30s và tự động refetch token mới mỗi khi hết hạn (`refetchInterval: 30_000` trên TanStack Query).
  3. **Không** lưu hay tự tính HMAC secret ở trình duyệt.

---

### 1.2. Trang `/attendance` — Bảng lịch sử quẹt thẻ (& quét thử)

#### a) Lấy lịch sử quẹt thẻ mới nhất (đã join sẵn tên nhân viên & cổng)
- **Request:** `GET /api/v1/attendance/events?limit=50`
  - Tham số lọc tùy chọn: `&employeeCode=EMP001`
- **Response (`200 OK`):**
```json
{
  "success": true,
  "message": null,
  "data": [
    {
      "id": "b6d9f1b4-...",
      "transactionId": "c3e2a1f0-...",
      "employeeId": "11111111-1111-1111-1111-111111111001",
      "employeeCode": "EMP001",
      "employeeName": "Nguyen Van An",
      "gateId": "22222222-2222-2222-2222-222222222001",
      "gateCode": "GATE_BD_IN_01",
      "gateName": "Cong Vao 01 - Binh Duong",
      "factoryCode": "Binh Duong",
      "direction": "IN",
      "status": "GRANTED",
      "occurredAt": "2026-11-29T10:00:12.123Z"
    }
  ]
}
```
- Giá trị `direction`: `"IN"` | `"OUT"`
- Giá trị `status`: `"GRANTED"` (quét online hoặc Edge xác thực Registry) | `"SYNCED_OFFLINE"` (Edge/Kiosk đồng bộ offline)

#### b) Lấy danh sách trạm cổng (nếu `/attendance` có dropdown chọn cổng quét thử)
- **Request:** `GET /api/v1/gates`
- Các cổng seed sẵn trong DB:
  - Backend / Portal: `GATE_BD_IN_01`, `GATE_BD_OUT_01`, `GATE_LA_IN_01`, `GATE_LA_OUT_01`
  - Edge Kiosk: `BD-GATE-01`, `BD-GATE-OUT-01`, `LA-GATE-01`, `LA-GATE-OUT-01`

#### c) Gửi lượt quẹt thẻ online
- **Request:** `POST /api/v1/attendance/scan` (hoặc `/api/attendance/scan`)
```json
{
  "qrPayload": "v1|EMP001|...",
  "gateCode": "GATE_BD_IN_01"
}
```
- **Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Attendance recorded and turnstile unlocked",
  "data": {
    "transactionId": "...",
    "employeeCode": "EMP001",
    "employeeName": "Nguyen Van An",
    "gateCode": "GATE_BD_IN_01",
    "factoryCode": "Binh Duong",
    "direction": "IN",
    "status": "GRANTED",
    "turnstileOpened": true,
    "occurredAt": "2026-11-29T10:00:12.123Z"
  }
}
```
- Các mã lỗi cần hiển thị rõ trên UI khi `!response.ok`:
  - `401 Unauthorized`: `QR_EXPIRED`, `QR_INVALID_SIGNATURE`, `INVALID_QR_FORMAT`
  - `409 Conflict`: `ANTI_PASSBACK_VIOLATION` (quét IN 2 lần liên tiếp hoặc OUT 2 lần liên tiếp), `REPLAY_NONCE_DETECTED`
  - `502 Bad Gateway`: `TURNSTILE_UNREACHABLE` / `TURNSTILE_UNLOCK_REJECTED` (transaction DB tự rollback, không tạo bản ghi `GRANTED`)

---

## 2. Contract cho Edge Kiosk (`:8090` — `edge-kiosk/`)

Các endpoint bên dưới khớp **1-1** với `HttpCoreAdapter` của `edge-kiosk` (trả JSON thô không bọc `ApiResponse`):

### 2.1. `GET /api/v1/cache?factoryId=BD`
- Trả danh sách nhân viên từ PostgreSQL (quy đổi `"Binh Duong"` → `"BD"`, `"Long An"` → `"LA"` theo `factoryId` được hỏi) kèm key `tmc-key-v1` / secret dùng chung với `/qr-token`, cộng thêm các mẫu `DEMO-*` khi `tmc.edge.include-demo-employees=true`.
- `version` có giá trị `>= 10` (cao hơn giá trị khởi tạo `0` của Edge và `2` của mock Python), `shiftStart` / `shiftEnd` ở dạng chuỗi ISO `"00:00:00"` và `"23:59:59.999999999"`.

### 2.2. `POST /api/v1/events/batch`
- **Request:** `{ "events": [ EdgeAttendanceEvent, ... ] }` (tối đa 100 phần tử/lô).
- **Response (`200 OK`):** `{ "acknowledgedEventIds": [ "..." ] }`.
- Idempotent theo `eventId` và `(transactionId, sequence)` (trùng payload trả lại ACK `200`; khác payload trả `409 Conflict`).
- Lưu bất biến vào bảng `edge_kiosk_events`, đồng thời các sự kiện `OPEN_CONFIRMED` của nhân viên tồn tại trong `employees` được tự động project sang `attendance_events` (`GRANTED` hoặc `SYNCED_OFFLINE`) để hiển thị ngay trên `/attendance`.

### 2.3. `POST /api/v1/heartbeat`
- **Request:** `{ "kioskId", "factoryId", "gateId", "direction", "pendingEvents", "at" }`.
- **Response (`200 OK`):** `true` (lưu/cập nhật bảng `edge_kiosk_heartbeats`).

### 2.4. Endpoint tra cứu Edge trên Backend (có bọc `ApiResponse<T>`)
- `GET /api/v1/edge/kiosks` — danh sách trạm Edge và số sự kiện tồn đọng lần heartbeat gần nhất.
- `GET /api/v1/edge/events?limit=50` — danh sách sự kiện thô đã nhận từ Edge Kiosk.

### 2.5. Cách trỏ `edge-kiosk` sang Backend Core (`:8080`) khi ghép demo
- **Chạy local (`mvnw spring-boot:run`):** đặt `CORE_URL=http://127.0.0.1:8080`.
- **Chạy qua Docker Compose (`docker-compose.edge.yml`):** sửa biến môi trường `CORE_URL=http://host.docker.internal:8080` cho service `edge-kiosk` (trên Docker Desktop Windows/macOS) hoặc gắn chung Docker network trỏ `http://backend:8080`.
