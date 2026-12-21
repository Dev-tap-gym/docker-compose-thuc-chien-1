# Nhà Trọ: hệ thống quản lý cho thuê phòng trọ

Ứng dụng web kết nối **chủ trọ** và **người thuê**. Chủ trọ đăng phòng, quản lý hợp đồng, bảo trì, doanh thu. Người thuê tìm phòng theo vị trí, xem chi tiết, đánh giá, gửi yêu cầu thuê và nhắn tin trực tiếp với chủ trọ. Quản trị viên duyệt tin đăng và quản lý tài khoản.

Demo: http://nhatro.tavantien.io.vn

## Tính năng

### Người thuê
- Đăng ký, đăng nhập bằng email hoặc Google / Facebook; xác nhận tài khoản và lấy lại mật khẩu qua email
- Tìm phòng, xem chi tiết kèm ảnh và vị trí trên Google Maps
- Bình luận, đánh giá phòng; lưu tin để xem sau; theo dõi chủ trọ
- Gửi yêu cầu thuê / liên hệ chủ trọ và theo dõi trạng thái yêu cầu
- Xem danh sách phòng đang thuê
- Nhắn tin thời gian thực với chủ trọ

### Chủ trọ
- Đăng, sửa, xoá phòng với nhiều ảnh, giá, tiện ích và vị trí trên bản đồ
- Quản lý trạng thái phòng: còn trống, đã cho thuê, đã trả phòng
- Quản lý hợp đồng thuê (đính kèm file hợp đồng)
- Quản lý bảo trì và chi phí bảo trì
- Xử lý yêu cầu của người thuê
- Xuất hoá đơn và biên bản trả phòng ra Excel
- Thống kê doanh thu theo tháng, biểu đồ tình trạng phòng
- Nhắn tin với người thuê

### Quản trị viên
- Duyệt tin đăng phòng trước khi hiển thị công khai
- Quản lý tài khoản: khoá / mở khoá, phân quyền
- Gửi email thông báo cho người dùng
- Thống kê toàn hệ thống

## Công nghệ

| Phần | Công nghệ |
|---|---|
| Frontend | React 18, React Router 6, Ant Design, MUI, Bootstrap, Chart.js, Google Maps API, SockJS + STOMP |
| Backend | Spring Boot 2.7 (Java 11), Spring Security, JWT, OAuth2 (Google, Facebook), Spring Data JPA / Hibernate, WebSocket, Spring Mail |
| Cơ sở dữ liệu | MySQL 8 |
| Triển khai | Docker, Docker Compose, Nginx reverse proxy |

## Kiến trúc

```
Trình duyệt ──► nhatro.tavantien.io.vn      ──► React (SPA)
           └──► api.nhatro.tavantien.io.vn  ──► Spring Boot REST API + WebSocket ──► MySQL
```

Frontend gọi API qua REST, xác thực bằng JWT gửi trong header `Authorization`. Chat dùng WebSocket (STOMP qua SockJS) tại `/ws`. File upload (ảnh phòng, hợp đồng, avatar) lưu trên server và phục vụ qua `/image/**`, `/document/**`.

## Cấu trúc thư mục

```
.
├── rent-manager-app/              Frontend React
│   └── src/
│       ├── page/user/             Trang người thuê
│       ├── page/rentaler/         Trang chủ trọ
│       ├── page/admin/            Trang quản trị
│       ├── page/messages/         Nhắn tin
│       ├── services/              Gọi API (axios, fetch)
│       └── constants/Connect.js   URL API
├── rental-management/             Backend Spring Boot
│   └── src/main/
│       ├── java/.../controller/   REST API
│       ├── java/.../services/     Nghiệp vụ
│       ├── java/.../domain/       Entity, DTO, request/response
│       ├── java/.../secruity/     JWT, OAuth2
│       └── resources/             application.yml, dữ liệu khởi tạo, mẫu email
├── docker-compose.yml
└── nginx/templates/
```

## Phân quyền

| Vai trò | Mã | Đăng nhập tại |
|---|---|---|
| Người thuê | `ROLE_USER` | `/login` |
| Chủ trọ | `ROLE_RENTALER` | `/login-rentaler` |
| Quản trị viên | `ROLE_ADMIN` | `/login-admin` |

## Chạy trên máy để phát triển

Yêu cầu: Java 11+, Node.js 18+, MySQL 8.

**Backend** (cổng 8080; database `rental_home` tự tạo khi chạy lần đầu):

```bash
cd rental-management
DB_USERNAME=root DB_PASSWORD=<mật khẩu MySQL> ./mvnw spring-boot:run
```

**Frontend** (cổng 3000, mặc định gọi API ở `http://localhost:8080`):

```bash
cd rent-manager-app
npm install
npm start
```

Các biến cấu hình khác (email, Google / Facebook login, JWT secret) xem trong `rental-management/src/main/resources/application.yml` và `.env.example`.

## Triển khai

Chạy toàn bộ hệ thống bằng Docker Compose sau Nginx reverse proxy: xem [DEPLOY.md](DEPLOY.md).
