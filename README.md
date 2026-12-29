# EventHub

Hệ thống quản lý sự kiện: đăng ký / giữ chỗ / thu–hoàn tiền / check-in QR / quản trị.

## Kiến trúc

```text
┌─────────────┐     /api/v1, /files      ┌──────────────────┐      JDBC      ┌─────────┐
│  Frontend   │ ───────────────────────► │  Backend (API)   │ ────────────► │  MySQL  │
│ React+Vite  │                          │ Spring Boot 3.4  │               │    8    │
│ Ant Design  │ ◄── JWT Bearer ────────── │ Java 21          │               └─────────┘
└─────────────┘                          └──────────────────┘
```

| Thành phần | Thư mục | Stack |
| --- | --- | --- |
| Frontend | `frontend/` | React 19, TypeScript, Vite, Ant Design 6, TanStack Query, Axios |
| Backend | `backend/` | Spring Boot 3.4, JPA, Security JWT, MapStruct, springdoc |
| Database | `docs/sql/` | MySQL 8 (`schema.sql`, `seed.sql`) |
| Docs / plan | `docs/` | PLAN-DB, PLAN-BE, PLAN-FE, wireframe UX |

### Backend

- Base path: `/api/v1`
- Auth: JWT (`Authorization: Bearer …`), 4 role: `ATTENDEE`, `CASHIER`, `CHECKIN`, `ADMIN`
- Envelope: `{ success, code, message, data }` — list dùng `PageResponse` (`items`, `page`, `size`, …)
- Upload tĩnh: `/files/**`
- Swagger: `http://localhost:8080/swagger-ui.html`

Module chính: auth, events, registrations, cashier/ledger, check-in, admin (events/categories/users/dashboard/report), settings, feedback.

### Frontend

- Route tiếng Việt (SRS); gọi API tiếng Anh `/api/v1`
- Dev: Vite proxy `/api`, `/files` → `http://localhost:8080`
- Docker: nginx phục vụ SPA + proxy `/api`, `/files` → service `backend`

### Docker Compose

```text
frontend (:5173→80) ──proxy──► backend (:8080) ──► mysql (:3306)
                                      ▲
                         init: docs/sql/schema.sql + seed.sql
```

## Yêu cầu

**Chạy local**

- JDK 21, Maven 3.9+
- Node.js 20+ (khuyến nghị 22)
- MySQL 8

**Chạy Docker**

- Docker + Docker Compose

## Chạy bằng Docker

```bash
docker compose up --build
```

| Service | URL |
| --- | --- |
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/v1/health |
| Swagger | http://localhost:8080/swagger-ui.html |
| MySQL | `localhost:3306` · DB `eventhub` · user/pass `eventhub` / `eventhub` (root/`root`) |

Lần đầu volume MySQL trống mới chạy init SQL. Muốn seed lại: `docker compose down -v` rồi `up --build`.

## Chạy local (dev)

### 1. Database

Tạo DB và nạp schema/seed:

```bash
mysql -u root -p < docs/sql/schema.sql
mysql -u root -p eventhub < docs/sql/seed.sql
```

Cấu hình mặc định BE (`backend/src/main/resources/application.yml`):

- URL: `jdbc:mysql://localhost:3306/eventhub?...`
- User: `root`, password: *(trống)* — chỉnh cho khớp máy bạn.

### 2. Backend

```bash
cd backend
mvn spring-boot:run
```

API: http://localhost:8080

Biến môi trường thường dùng:

| Biến | Ý nghĩa |
| --- | --- |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | Kết nối MySQL |
| `APP_JWT_SECRET` | Khóa ký JWT, tối thiểu 32 byte. Để trống: khóa ngẫu nhiên, khởi động lại là phải đăng nhập lại |
| `APP_FRONTEND_URL` | Địa chỉ đưa vào link trong email |
| `APP_CORS_ORIGINS` | Origin được gọi API. Chạy frontend ở cổng khác 5173 phải đặt lại, nếu không đăng nhập báo `Invalid CORS request` |
| `SPRING_PROFILES_ACTIVE=mail` + `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD` | Gửi email thật. Mặc định email chỉ ghi ra log |
| `SMTP_AUTH=true`, `SMTP_STARTTLS=true` | Bắt buộc với máy chủ cần đăng nhập và TLS (thường là cổng 587). Mặc định tắt |
| `APP_MAIL_FROM` | Địa chỉ người gửi, phải là địa chỉ máy chủ SMTP cho phép |

Database đã có dữ liệu từ phiên bản cũ: sao lưu rồi chạy lần lượt `2026-12-audit-review.sql` và `2026-12-hidden-event-completion.sql` trong `docs/sql/migrations/` trước khi khởi động bản mới.

Dữ liệu demo: chạy `docs/sql/schema.sql`, `seed.sql` rồi `demo.sql`. Ngày sự kiện tính theo lúc chạy; chạy lại cả ba file để làm mới (xóa toàn bộ dữ liệu cũ).

Windows báo `Unable to establish loopback connection` khi chạy Java: đặt
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/Temp` (thư mục có thật, đường dẫn ngắn).

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

App: http://localhost:5173 (proxy tự chuyển `/api` và `/files` sang BE).

Backend chạy cổng khác 8080: chép `frontend/.env.example` thành `.env.local` và sửa `VITE_PROXY_TARGET`.

## Deploy bản demo miễn phí (Cloudflare Tunnel)

Cách này cho một địa chỉ `https://….trycloudflare.com` mở được từ mọi nơi, không cần tài khoản hay tên miền. Hệ thống vẫn chạy trên
máy của bạn, Cloudflare chỉ chuyển tiếp. Hợp để demo; **không dùng cho dữ liệu thật**.

Vercel và Cloudflare Pages chỉ chạy được phần giao diện, không chạy được backend Java và MySQL.

### Windows, chạy bằng một lệnh

1. Cài JDK 21, Maven 3.9+, Node.js 20+, MySQL 8 và cloudflared:

   ```powershell
   winget install --id Cloudflare.cloudflared
   ```

2. Mở cửa sổ PowerShell mới ở thư mục gốc của repo. Nếu MySQL có mật khẩu root thì đặt trước:

   ```powershell
   $env:MYSQL_PWD = 'mat-khau-root'
   ```

3. Lần đầu, nạp dữ liệu demo và chạy. **`-ResetData` xóa toàn bộ database `eventhub` đang có.**

   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\demo-tunnel.ps1 -ResetData
   ```

4. Chờ dòng `Địa chỉ demo:` rồi gửi link đó cho người xem. Nhấn Ctrl+C để dừng.

Các lần sau bỏ `-ResetData` để giữ dữ liệu. Sau khi kéo code mới thì thêm `-Rebuild`. Nếu chưa có `mysql` trong PATH, thêm
`-Mysql "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe"`. Xem các tùy chọn khác: `Get-Help .\scripts\demo-tunnel.ps1 -Full`.

### macOS, Linux

1. Nạp dữ liệu: chạy lần lượt `docs/sql/schema.sql`, `seed.sql`, `demo.sql` (xóa dữ liệu cũ).
2. Build: `mvn -f backend/pom.xml -DskipTests package` và `cd frontend && npm ci && npm run build`.
3. Mở tunnel trước để lấy địa chỉ, giữ cửa sổ này mở:

   ```bash
   cloudflared tunnel --url http://127.0.0.1:5173
   ```

4. Chạy backend với địa chỉ vừa nhận, rồi chạy giao diện ở cửa sổ khác:

   ```bash
   export APP_FRONTEND_URL=https://dia-chi-vua-nhan.trycloudflare.com
   export APP_JWT_SECRET=$(openssl rand -base64 48)
   export SPRING_DATASOURCE_PASSWORD='mat-khau-root'
   java -jar backend/target/event-hub-backend-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1 --app.cors.origins=$APP_FRONTEND_URL
   ```

   ```bash
   cd frontend && npm run preview -- --host 127.0.0.1
   ```

### Lưu ý

- Địa chỉ đổi mỗi lần chạy và hết tác dụng khi tắt máy hoặc máy ngủ.
- Ai có link đều đăng nhập được bằng [tài khoản demo](#tài-khoản-demo-seed), kể cả quản trị. Đừng nhập thông tin thật.
- Email chỉ ghi vào `backend/target/demo-logs/backend.out.log`, kể cả link đặt lại mật khẩu. Muốn gửi thật: đặt `SPRING_PROFILES_ACTIVE=mail`
  và các biến `SMTP_*` ở [bảng trên](#2-backend) trong cùng cửa sổ trước khi chạy script.
- Quét QR bằng camera cần HTTPS nên phải mở bằng link công khai, không dùng `http://<địa-chỉ-IP>`.
- Đăng nhập báo `Invalid CORS request`: backend đang chạy với địa chỉ cũ. Dừng và chạy lại.

## Kiểm thử

```bash
cd backend
mvn test      # unit test
mvn verify    # unit + integration test trên MySQL thật, tự tạo database eventhub_it1_test / eventhub_it2_test
```

Integration test dùng MySQL ở `localhost:3306`; đổi bằng `EVENTHUB_TEST_DB_HOST`, `EVENTHUB_TEST_DB_USERNAME`, `EVENTHUB_TEST_DB_PASSWORD`. Các database `eventhub_it*_test` bị xóa trắng mỗi lần chạy.

```bash
cd frontend
npm run lint
npm test      # unit test (vitest)
npm run e2e   # Playwright trên hệ thống đang chạy, cần backend + frontend + dữ liệu seed
```

E2E tạo sự kiện và tài khoản thật trong database đang nối tới, chỉ chạy với database dev, mỗi lúc một lượt. `E2E_BASE_URL` đổi địa chỉ frontend,
`E2E_CHANNEL=msedge` (hoặc `chrome`) dùng trình duyệt có sẵn thay cho Chromium của Playwright.

## Tài khoản demo (seed)

| Role | Email | Mật khẩu |
| --- | --- | --- |
| ADMIN | `admin@eventhub.local` | `Admin@12345` |
| CASHIER | `cashier@eventhub.local` | `Cashier@12345` |
| CHECKIN | `checkin@eventhub.local` | `Checkin@12345` |
| ATTENDEE | `attendee@eventhub.local` | `Attendee@12345` |

Sau login FE redirect theo role: ATTENDEE `/` · CASHIER `/thu-ngan` · CHECKIN `/check-in` · ADMIN `/quan-tri`.

## Cấu trúc thư mục (rút gọn)

```text
event-hub/
├── backend/           # Spring Boot API + Dockerfile
├── frontend/          # React SPA + Dockerfile + nginx.conf
├── docs/              # SQL, plan, wireframe
├── scripts/           # demo-tunnel.ps1: deploy bản demo
├── audit/             # Báo cáo audit, truy vết yêu cầu, bàn giao
├── docker-compose.yml # mysql + backend + frontend
└── README.md
```

## Tài liệu thêm

- [docs/GHI-CHU-THAY-DOI.md](docs/GHI-CHU-THAY-DOI.md) — thay đổi so với bản `main` cũ  
- [docs/PLAN-DB.md](docs/PLAN-DB.md) — mô hình dữ liệu  
- [docs/PLAN-BE.md](docs/PLAN-BE.md) — API & sprint BE  
- [docs/PLAN-FE.md](docs/PLAN-FE.md) — màn hình & sprint FE  
- [docs/Wireframe_EventHub.html](docs/Wireframe_EventHub.html) — wireframe UX (tham khảo luồng)
