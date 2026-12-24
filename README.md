# Nhà Trọ: hệ thống quản lý cho thuê phòng trọ

Ứng dụng web kết nối **chủ trọ** và **người thuê**. Chủ trọ đăng phòng, quản lý hợp đồng, bảo trì, doanh thu. Người thuê tìm phòng theo vị trí, xem chi tiết, đánh giá, gửi yêu cầu thuê và nhắn tin trực tiếp với chủ trọ. Quản trị viên duyệt tin đăng và quản lý tài khoản.

Tên miền triển khai dự kiến: https://nhatro.tavantien.io.vn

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
| Frontend | React 19, Vite 8, React Router 7, Semantic UI CSS, MUI, Bootstrap, Chart.js, Google Maps API, SockJS + STOMP |
| Backend | Spring Boot 4.2 (Java 21), Spring Security, JWT, OAuth2 (Google, Facebook), Spring Data JPA / Hibernate, WebSocket, Brevo API |
| Cơ sở dữ liệu | MySQL 8 |
| Triển khai | Docker Compose cho ứng dụng và MySQL, Nginx và Certbot trên VPS |

## Kiến trúc

```
Trình duyệt ──► nhatro.tavantien.io.vn      ──► React (SPA)
           └──► api-nhatro.tavantien.io.vn  ──► Spring Boot REST API + WebSocket ──► MySQL
```

Frontend gọi API qua REST, xác thực bằng JWT gửi trong header `Authorization`. Chat dùng WebSocket (STOMP qua SockJS) tại `/ws`. Ảnh phòng và ảnh đại diện mới lưu trên Cloudinary. Hợp đồng và phiếu bảo trì PDF vẫn lưu trong volume `uploads`.

## Gửi email qua Brevo

Tạo [API key trong Brevo](https://help.brevo.com/hc/en-us/articles/40159485019794-Create-and-manage-your-API-keys) và xác minh địa chỉ gửi. Điền các biến sau trong `.env` ở thư mục gốc. Dùng API key v3 cho kết nối HTTPS, không dùng khóa SMTP.

```dotenv
BREVO_API_KEY=
MAIL_FROM=
MAIL_FROM_NAME=Nhà Trọ
MAIL_CONTACT_TO=
```

- `BREVO_API_KEY` và `MAIL_FROM` là bắt buộc để gửi thư. Chỉ backend nhận khóa. Khi thiếu cấu hình, API trả HTTP 503 cho thao tác gửi email.
- `MAIL_FROM` là địa chỉ gửi đã xác minh. `MAIL_CONTACT_TO` là hộp thư nhận phản hồi từ trang Liên hệ, mặc định dùng `MAIL_FROM`. Nếu địa chỉ gửi không nhận thư, hãy đặt riêng hộp thư liên hệ.
- Thư hỏi thuê từ trang chi tiết phòng gửi đến chủ trọ. Chủ trọ có thể trả lời trực tiếp địa chỉ người hỏi qua `Reply-To`.
- Đăng ký và quên mật khẩu sử dụng các mẫu HTML trong backend. Đường dẫn trong thư lấy từ `APP_FRONTEND_URL`. Kết quả thành công nghĩa là Brevo đã nhận yêu cầu. Kiểm tra trạng thái chuyển phát trong nhật ký giao dịch của Brevo.

Sau khi đổi biến trên VPS, chạy `docker compose up -d --no-deps api`. Khi chạy trực tiếp bằng Maven, đặt các biến trong môi trường của tiến trình Java. Không đưa khóa vào React hoặc commit file `.env`.

## Cấu hình ảnh trên Cloudinary

Lấy thông tin trong mục **API Keys** của Cloudinary và điền vào `.env` ở thư mục gốc trước khi chạy Docker Compose.

```dotenv
CLOUDINARY_CLOUD_NAME=
CLOUDINARY_API_KEY=
CLOUDINARY_API_SECRET=
```

Chỉ container `api` nhận ba biến này. Khi chạy Spring Boot trực tiếp, đặt chúng trong môi trường của tiến trình Java. Sau khi đổi khóa trên VPS, chạy `docker compose up -d --no-deps api` để áp dụng cấu hình.

- API nhận ảnh JPEG, PNG và WebP tối đa 10 MB mỗi ảnh. Trong Docker Compose, API xử lý phần tải lên tạm thời trong RAM và gửi ảnh đến Cloudinary với tiền tố `nhatro/rooms/` hoặc `nhatro/avatars/`.
- MySQL lưu URL HTTPS do Cloudinary trả về. Khi thiếu khóa hoặc tải ảnh thất bại, API báo lỗi và không lưu ảnh vào volume. Sửa tin mà không chọn ảnh mới sẽ giữ nguyên ảnh cũ.
- Ảnh cũ trên VPS chưa được chuyển tự động. Giữ volume `uploads` để tiếp tục phục vụ tài liệu và ảnh cũ. Khi thay ảnh, các ảnh đã lưu trước đó trên Cloudinary vẫn được giữ lại.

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
└── nginx/conf.d/
    ├── nhatro.tavantien.io.vn.conf
    └── api-nhatro.tavantien.io.vn.conf
```

## Phân quyền

| Vai trò | Mã | Đăng nhập tại |
|---|---|---|
| Người thuê | `ROLE_USER` | `/login` |
| Chủ trọ | `ROLE_RENTALER` | `/login-rentaler` |
| Quản trị viên | `ROLE_ADMIN` | `/login-admin` |

## Giới hạn yêu cầu trong Spring Boot

API dùng [Bucket4j](https://bucket4j.com/8.10.1/toc.html) để cấp lại lượt dần theo thời gian. Ví dụ, một IP có thể đăng nhập 6 lần liên tiếp khi còn đủ lượt, sau đó nhận thêm 1 lượt mỗi 6 giây. Khi hết lượt, API trả HTTP `429` kèm thông báo tiếng Việt và header `Retry-After` tính bằng giây.

| Thao tác | Lượt tối đa có sẵn cho mỗi IP | Lượt cấp lại mỗi phút cho mỗi IP | Giới hạn bổ sung |
|---|---:|---:|---|
| Đăng nhập | 6 | 10 | 5 lần sai/phút cho mỗi email. Đăng nhập thành công được hoàn lại lượt theo email. |
| Đăng ký, quên mật khẩu, liên hệ, gửi email | 4 | 5 | 5 lượt/phút cho mỗi tài khoản đăng nhập. Đăng ký và quên mật khẩu dùng chung 3 lượt/phút cho mỗi email. Form liên hệ có 3 lượt/phút cho mỗi địa chỉ phản hồi. |
| POST hoặc PUT dạng multipart | 6 | 20 | 20 lượt/phút cho mỗi tài khoản. Một yêu cầu có nhiều tệp vẫn tính một lượt. |

Các hạn mức ở [RateLimits.java](rental-management/src/main/java/com/cntt/rentalmanagement/services/RateLimits.java) áp dụng cho một tiến trình API. Caffeine giữ tối đa 20.000 bộ đếm trong RAM và loại bỏ bộ đếm sau 10 phút không dùng. Khởi động lại API sẽ đặt lại hạn mức. Khi chạy nhiều bản sao API, cần dùng kho dữ liệu chung nếu muốn áp dụng cùng hạn mức trên toàn hệ thống.

Giữ API ở `127.0.0.1:18081`. Nginx trên VPS ghi đè `X-Forwarded-For` bằng `$remote_addr` để Spring nhận IP của máy kết nối. Nếu đã cài bản Nginx cũ, sau khi cập nhật API hãy bỏ các khối `map` cho login, mail, upload và các dòng `limit_req*` của dự án trong file API trên VPS để tránh giới hạn hai lần. Giữ `map $http_upgrade` cho WebSocket và các dòng SSL của Certbot. Chạy `sudo nginx -t && sudo systemctl reload nginx`.

## Chạy trên máy để phát triển

Yêu cầu: Java 21+, Node.js 22.12+, MySQL 8.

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

## Triển khai trên VPS

Cài Docker Engine, Docker Compose v2 trở lên, Nginx và [Certbot có plugin Nginx](https://certbot.eff.org/instructions?ws=nginx&os=snap) trên VPS. Trỏ hai bản ghi A `nhatro` và `api-nhatro` trong zone `tavantien.io.vn` về IP VPS. Nếu có bản ghi AAAA, đảm bảo truy cập được qua IPv6. Mở TCP 80 và 443 cho Nginx trên VPS.

| Tên miền trên Nginx của VPS | Đích HTTP trên VPS | Container |
|---|---|---|
| `nhatro.tavantien.io.vn` | `127.0.0.1:18080` | `web:80` |
| `api-nhatro.tavantien.io.vn` | `127.0.0.1:18081` | `api:8080` |

MySQL chỉ dùng mạng nội bộ Docker. Nginx trong image `web` phục vụ file tĩnh của React. Nginx trên VPS nhận kết nối công khai và quản lý HTTPS cùng Certbot. Nếu một trong hai cổng nội bộ đã có dịch vụ khác, sửa cổng tương ứng ở cả `docker-compose.yml` và `proxy_pass` trước khi triển khai.

### 1. Chuẩn bị cấu hình

Chạy trong thư mục dự án, ví dụ `/opt/nhatro`. Chỉ tạo `.env` lần đầu. Giữ lại mật khẩu khi dùng lại volume MySQL.

```bash
umask 077
test -f .env || cp .env.example .env
chmod 600 .env
```

| Biến | Giá trị cần đặt |
|---|---|
| `DOMAIN`, `PUBLIC_SCHEME` | `nhatro.tavantien.io.vn` và `https`. Đây là URL công khai sau khi cấp chứng chỉ. Nếu đổi tên miền, sửa cả hai file Nginx và lệnh Certbot. |
| `DB_ROOT_PASSWORD`, `DB_PASSWORD` | Hai mật khẩu riêng, có thể tạo từng giá trị bằng `openssl rand -hex 32`. |
| `APP_TOKEN_SECRET` | Tạo một lần bằng `openssl rand -hex 64`. Đổi khóa sẽ buộc mọi người đăng nhập lại. |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Đặt cả hai để tạo admin đầu tiên, dùng địa chỉ mới và mật khẩu từ 14 ký tự, tối đa 72 byte. Bỏ trống cả hai nếu đã có admin. |
| `BREVO_API_KEY`, `MAIL_FROM`, `MAIL_CONTACT_TO` | Cần khóa và người gửi đã xác minh để đăng ký, khôi phục tài khoản và gửi email. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Cần cho ảnh phòng và avatar. |
| `GOOGLE_MAPS_BROWSER_KEY` | Tùy chọn. Khóa Maps hiện trong trình duyệt nên [giới hạn theo website và API](https://developers.google.com/maps/api-security-best-practices). Nếu thiếu khóa, có thể nhập địa chỉ thủ công. |
| Google, Facebook | Tùy chọn. Callback là `https://api-nhatro.tavantien.io.vn/oauth2/callback/google` hoặc `/oauth2/callback/facebook`. |

Dùng dấu nháy đơn bao quanh mật khẩu có ký tự đặc biệt trong `.env`. Nếu nâng cấp từ bản cũ, sao lưu database và file PDF trước khi chạy. Hibernate sẽ bổ sung cột cho liên kết xác minh, phiên đăng nhập, người thuê và người gửi yêu cầu. Dữ liệu cũ chưa có ID người thuê hoặc ID người gửi cần đối chiếu trước khi gán. Bản mới không cấp quyền xem dữ liệu cũ chỉ dựa vào số điện thoại. Các phiên và liên kết email cũ hết hiệu lực.

### 2. Khởi động ba dịch vụ Docker

```bash
./scripts/deploy.sh
curl -fsS -o /dev/null http://127.0.0.1:18080/
curl -fsS http://127.0.0.1:18081/health
```

Script build ứng dụng, đợi các container sẵn sàng và in trạng thái. Đường dẫn `/health` trả `OK` khi API truy vấn được MySQL. Nếu từng chạy bản có reverse proxy trong Docker, dừng riêng container reverse proxy cũ để giải phóng 80 và 443 trước khi khởi động Nginx trên VPS.

### 3. Cài hai cấu hình HTTP trên VPS lần đầu

Đảm bảo Nginx nạp `/etc/nginx/conf.d/*.conf` trong khối `http`. Kiểm tra hai tên miền chưa được khai báo ở site khác. Sao lưu cấu hình Nginx trước khi chỉnh sửa. Các lệnh sau giữ nguyên file đã có để tránh ghi đè cấu hình do Certbot quản lý.

```bash
sudo cp -n nginx/conf.d/nhatro.tavantien.io.vn.conf /etc/nginx/conf.d/
sudo cp -n nginx/conf.d/api-nhatro.tavantien.io.vn.conf /etc/nginx/conf.d/
sudo nginx -t && sudo systemctl reload nginx
curl -fsS http://api-nhatro.tavantien.io.vn/health
```

Nếu Nginx chưa chạy, dùng `sudo systemctl enable --now nginx` sau khi kiểm tra cú pháp thành công.

### 4. Cấp HTTPS bằng Certbot trên VPS

Chạy khi cả hai tên miền đã trỏ đúng VPS. [Plugin Nginx của Certbot](https://eff-certbot.readthedocs.io/en/stable/using.html#nginx) cập nhật hai file trên VPS. Dùng địa chỉ liên hệ khi Certbot yêu cầu.

```bash
sudo certbot --nginx --redirect -d nhatro.tavantien.io.vn -d api-nhatro.tavantien.io.vn
sudo nginx -t
curl -fsSI https://nhatro.tavantien.io.vn/
curl -fsS https://api-nhatro.tavantien.io.vn/health
sudo certbot renew --dry-run
```

Kiểm tra lịch gia hạn của Certbot trên VPS bằng `systemctl list-timers --all | grep -i certbot` hoặc kiểm tra cron của gói đã cài. Khi cập nhật ứng dụng, chỉ cần chạy lại `./scripts/deploy.sh`. Giữ các file Nginx có cấu hình SSL trên VPS. Nếu sửa proxy, cập nhật phần thay đổi vào file trên VPS rồi kiểm tra và reload Nginx.

Đăng nhập tại `https://nhatro.tavantien.io.vn/login-admin`. Sau khi xác nhận admin đã hoạt động, xóa giá trị cả hai biến `ADMIN_*` trong `.env` và chạy `docker compose up -d --no-deps api`. Tài khoản đã lưu trong MySQL. Ứng dụng không tự nâng quyền tài khoản cũ.

Liên kết xác nhận email dùng một lần trong 24 giờ. Liên kết đặt lại mật khẩu dùng một lần trong 15 phút. Yêu cầu mới hủy liên kết cũ. Tài khoản chưa xác nhận có thể dùng trang quên mật khẩu để gửi lại thư xác nhận. Chủ trọ phải đăng nhập để mở PDF của phòng mình quản lý.

Giới hạn RAM mặc định cho API, MySQL và web lần lượt là 1024, 768 và 128 MiB. Có thể chỉnh bằng `API_MEM_LIMIT`, `DB_MEM_LIMIT`, `WEB_MEM_LIMIT`. Chừa thêm bộ nhớ cho hệ điều hành và bước build.

### 5. Sao lưu

Trên VPS có dịch vụ cron, dùng cùng tài khoản có quyền chạy Docker Compose.

```bash
./scripts/backup.sh
./scripts/install-cron.sh
crontab -l
```

Theo giờ máy chủ, cron sao lưu MySQL và volume PDF lúc 02:17 mỗi ngày. Nếu từng cài lịch cũ của dự án, chạy lại script cài cron để bỏ tác vụ gia hạn trong Docker. Xem `backups/maintenance.log`. Thư mục sao lưu hoàn tất có `SHA256SUMS`. Chạy `sha256sum -c SHA256SUMS` trong thư mục đó để kiểm tra. Lưu một bản ngoài VPS và theo dõi dung lượng ổ đĩa vì script không tự xóa bản cũ. Sao lưu riêng `.env` ở nơi bảo mật. Ảnh Cloudinary nằm ngoài bản sao lưu này.

Để thử trên máy riêng chưa có DNS, đặt `PUBLIC_SCHEME=http`, ánh xạ hai tên miền về IP máy thử và thực hiện đến hết bước 3. Không dùng chế độ HTTP cho dữ liệu thật.
