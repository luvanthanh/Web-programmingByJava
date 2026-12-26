# Hướng dẫn chạy dự án Smart Sales

## Yêu cầu

- Git
- Docker Desktop

## 1. Clone dự án

```bash
git clone https://github.com/luvanthanh/Web-programmingByJava.git
cd Web-programmingByJava
```

## 2. Chạy bằng Docker

Mở Docker Desktop, sau đó chạy lệnh sau trong thư mục gốc của dự án:

```bash
docker compose up --build -d
```

Dự án sẽ tự chạy 3 thành phần:

- MySQL
- Backend Spring Boot
- Frontend React

## 3. Truy cập ứng dụng

Mở trình duyệt:

**Frontend:**

http://localhost:5173

**Backend:**

http://localhost:8080

### Đường dẫn dành cho người dùng

Thêm đường dẫn sau vào sau `http://localhost:5173`:

| Trang | Đường dẫn |
|---|---|
| Trang chủ | `/` |
| Sản phẩm | `/products` |
| Chi tiết sản phẩm | `/products/:id` |
| Giỏ hàng | `/cart` |
| Thanh toán | `/checkout` |
| Tài khoản | `/account` |
| Đơn hàng | `/orders` |
| Chi tiết đơn hàng | `/orders/:id` |
| Đánh giá | `/reviews` |
| Đăng nhập | `/login` |
| Đăng ký | `/register` |

## 4. Kiểm tra hoặc dừng dự án

Xem trạng thái các container:

```bash
docker compose ps
```

Dừng dự án:

```bash
docker compose down
```

Xóa dữ liệu MySQL và chạy lại từ đầu:

```bash
docker compose down -v
docker compose up --build -d
```
