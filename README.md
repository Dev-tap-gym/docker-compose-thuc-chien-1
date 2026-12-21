# Rental Management – Docker Compose

Hệ thống quản lý phòng trọ gồm React (`rent-manager-app`), Spring Boot (`rental-management`) và MySQL, đứng sau một Nginx reverse proxy phân luồng theo domain/subdomain.

```
                                    ┌─ Host: nhatro.tavantien.io.vn     → web (React)
Client ──► :80 reverse-proxy (nginx)┤
                                    └─ Host: api.nhatro.tavantien.io.vn → api (Spring Boot) ──► db (MySQL 8)
```

Chỉ `reverse-proxy` mở cổng ra ngoài. `web`, `api`, `db` nằm trong mạng nội bộ của Docker.

## Cấu trúc

```
.
├── docker-compose.yml
├── .env.example
├── nginx/templates/
│   ├── default.conf.template   host lạ / truy cập bằng IP → chặn (444)
│   ├── web.conf.template       DOMAIN      → web
│   └── api.conf.template       api.DOMAIN  → api
├── rent-manager-app/           React  → Dockerfile build ra nginx tĩnh
└── rental-management/          Spring Boot → Dockerfile build ra JRE 11
```

`${DOMAIN}` trong các file nginx được thay bằng giá trị trong `.env` mỗi khi container khởi động.

## DNS

Trên Cloudflare (zone `tavantien.io.vn`):

| Type | Name         | Value   | Proxy    |
|------|--------------|---------|----------|
| A    | `nhatro`     | IP VPS  | DNS only |
| A    | `api.nhatro` | IP VPS  | DNS only |

Để **DNS only**: SSL miễn phí của Cloudflare không phủ subdomain 2 cấp như `api.nhatro.tavantien.io.vn`.

## Deploy lên VPS

```bash
curl -fsSL https://get.docker.com | sh
ufw allow OpenSSH && ufw allow 80/tcp && ufw --force enable

git clone https://github.com/Dev-tap-gym/docker-compose-thuc-chien-1.git
cd docker-compose-thuc-chien-1
cp .env.example .env
sed -i "s|^DB_ROOT_PASSWORD=$|DB_ROOT_PASSWORD=$(openssl rand -hex 16)|; s|^DB_PASSWORD=$|DB_PASSWORD=$(openssl rand -hex 16)|; s|^APP_TOKEN_SECRET=$|APP_TOKEN_SECRET=$(openssl rand -hex 64)|" .env

docker compose up -d --build --wait
docker compose ps
```

Mở `http://nhatro.tavantien.io.vn` (web) và `http://api.nhatro.tavantien.io.vn` (api).

## Kiểm tra

```bash
docker compose exec reverse-proxy sh -c 'for f in /etc/nginx/conf.d/*.conf; do echo "=== $f"; cat $f; done'
docker compose exec reverse-proxy nginx -t

curl -si http://nhatro.tavantien.io.vn/     | head -5
curl -si http://api.nhatro.tavantien.io.vn/ | head -5
curl -si -H "Host: abc.com" http://localhost/
```

Chưa trỏ DNS thì giả lập bằng header `Host`:

```bash
curl -si -H "Host: nhatro.tavantien.io.vn"     http://localhost/ | head -5
curl -si -H "Host: api.nhatro.tavantien.io.vn" http://localhost/ | head -5
```

## Biến môi trường (`.env`)

| Biến | Bắt buộc | Ý nghĩa |
|---|---|---|
| `DOMAIN` | ✓ | Domain chính, API chạy ở `api.DOMAIN` |
| `DB_ROOT_PASSWORD` | ✓ | Mật khẩu root MySQL |
| `DB_PASSWORD` | ✓ | Mật khẩu user MySQL của app |
| `APP_TOKEN_SECRET` | ✓ | Khoá ký JWT, tối thiểu 64 ký tự |
| `DB_USER` | | User MySQL của app, mặc định `rental` |
| `HTTP_PORT` | | Cổng public, mặc định `80` |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | | Gmail + App Password để gửi mail xác nhận / quên mật khẩu |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | | Đăng nhập Google |
| `FACEBOOK_CLIENT_ID`, `FACEBOOK_CLIENT_SECRET` | | Đăng nhập Facebook |

Thiếu biến bắt buộc thì `docker compose` báo lỗi ngay khi chạy.

## Vận hành

```bash
docker compose ps
docker compose logs -f --tail=100 api
docker compose restart api
git pull && docker compose up -d --build --wait
```

| Lỗi | Cách xử lý |
|---|---|
| `port 80 ... address already in use` | `systemctl disable --now nginx apache2` |
| `Access denied for user 'rental'` | Volume DB từ bản cũ: `docker compose down -v` rồi `up` lại (mất dữ liệu DB) |
| Web mở được nhưng gọi API lỗi | Đổi `DOMAIN` xong phải build lại web: `docker compose up -d --build web` |
