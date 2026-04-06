# 💬 Hướng Dẫn Sử Dụng Chức Năng Chat User - Admin

## 📋 Tổng Quan

Chức năng chat cho phép người dùng liên hệ trực tiếp với admin để được hỗ trợ, giải đáp thắc mắc, và giải quyết các vấn đề về đơn hàng.

---

## 👤 Hướng Dẫn Cho User

### 1. Truy Cập Trang Chat
- Đăng nhập vào tài khoản
- Click vào menu **"Chat"** ở thanh navbar
- Hoặc truy cập trực tiếp: `http://localhost:8081/chat`

### 2. Gửi Tin Nhắn
1. Cuộn xuống phần **"Chat Input"** ở cuối trang
2. Nhập nội dung tin nhắn vào ô input
3. Click nút **"Gửi"** hoặc nhấn Enter
4. Tin nhắn sẽ được hiển thị ở phía bên phải (màu cam gradient)

### 3. Xem Tin Nhắn từ Admin
- Tin nhắn từ admin sẽ hiển thị ở phía bên trái
- Mỗi tin nhắn hiển thị thời gian gửi (HH:mm)
- Trang tự động load lại mỗi 5 giây để kiểm tra tin nhắn mới

### 4. Thông Tin Khác
- Tên admin: **Admin SportShop**
- Trạng thái: **Đang hoạt động** (xanh lá)
- Có thể chat bất cứ lúc nào

---

## 👨‍💼 Hướng Dẫn Cho Admin

### 1. Truy Cập Trang Quản Lý Chat
- Đăng nhập với tài khoản admin
- Từ menu **"Quản trị"** → Click **"Chat"**
- Hoặc truy cập: `http://localhost:8081/admin/chat`

### 2. Xem Danh Sách User
- Trang hiển thị tất cả user có tin nhắn
- Mỗi user được hiển thị:
  - Avatar (chữ cái đầu tiên của tên)
  - Tên đầy đủ
  - Email
- Có badge chỉ số tin nhắn chưa đọc (nếu có)

### 3. Xem Chi Tiết Chat Với User
1. Click vào user muốn chat
2. Trang hiển thị lịch sử chat đầy đủ
3. Phía dưới có ô input để gửi tin nhắn
4. Thông tin user được hiển thị bên phải

### 4. Gửi Tin Nhắn
1. Nhập nội dung tin nhắn
2. Click nút **"Gửi"** hoặc nhấn Enter
3. Tin nhắn sẽ hiển thị ở phía trái (màu gradient nhạt)
4. Thời gian gửi được ghi lại (HH:mm dd/MM)

### 5. Theo Dõi Tin Nhắn Chưa Đọc
- Badge đỏ (**Unread Messages**) ở top trang
- Hiển thị số lượng tin nhắn chưa đọc từ tất cả user
- Tự động cập nhật khi đọc tin nhắn

### 6. Thông Tin User
Khi xem chi tiết chat, admin có thể xem:
- **Thông tin khách hàng**: Tên, Email, Username
- **Hoạt động**: Thời gian tạo tài khoản, Trạng thái

---

## 🗄️ Cấu Trúc Database

### Bảng `chats`
```sql
CREATE TABLE chats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    message LONGTEXT NOT NULL,
    sender_type VARCHAR(20) NOT NULL DEFAULT 'USER',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
```

**Các cột**:
- `id`: ID duy nhất của tin nhắn
- `user_id`: ID của user gửi/nhận tin nhắn
- `message`: Nội dung tin nhắn
- `sender_type`: Loại người gửi ("USER" hoặc "ADMIN")
- `is_read`: Đã đọc hay chưa
- `created_at`: Thời gian tạo tin nhắn

---

## 📁 File & Thư Mục

### Models
- `src/main/java/com/example/demo/model/Chat.java` - Entity Chat

### Repositories
- `src/main/java/com/example/demo/repository/ChatRepository.java` - Repository Chat

### Services
- `src/main/java/com/example/demo/service/ChatService.java` - Service xử lý logic chat

### Controllers
- `src/main/java/com/example/demo/controller/ChatController.java` - Controller cho user
- `src/main/java/com/example/demo/controller/AdminChatController.java` - Controller cho admin

### Templates
- `src/main/resources/templates/chat/user-chat.html` - Giao diện chat cho user
- `src/main/resources/templates/admin/chat-management.html` - Giao diện quản lý chat
- `src/main/resources/templates/admin/chat-detail.html` - Giao diện chi tiết chat

---

## 🎨 Giao Diện

### Màu Sắc
- **Primary**: `#FF6B35` (Cam)
- **Secondary**: `#FF8C42` (Cam nhạt)
- **Text**: `#f1f5f9` (Trắng xám)
- **Background**: `rgba(10, 14, 39, 0.8)` (Xanh đen)

### Tin Nhắn
- **Tin của User**: Gradient cam, căn phải
- **Tin của Admin**: Nền nhạt, border cam, căn trái
- **Tự động scroll**: Trang tự động cuộn xuống tin nhắn mới nhất
- **Auto refresh**: Mỗi 3-5 giây tự động load tin nhắn mới

---

## ⚡ Tính Năng Nổi Bật

✅ **Real-time**
- Auto refresh tin nhắn
- Tự động đánh dấu tin nhắn đã đọc

✅ **Responsive Design**
- Hoạt động tốt trên desktop, tablet, mobile
- Giao diện thân thiện

✅ **User Friendly**
- Dễ sử dụng
- Không cần trang web hoặc ứng dụng riêng
- Integrated vào hệ thống hiện tại

✅ **Security**
- Chỉ user đã đăng nhập mới có thể chat
- Chỉ admin mới có thể quản lý chat

---

## 🔧 Cấu Hình

### Tự động Load Lại
Để thay đổi tần suất load lại tin nhắn, sửa giá trị `setInterval()` trong template:

**User Chat** (`user-chat.html`):
```javascript
setInterval(() => {
    location.reload();
}, 5000); // 5 giây
```

**Admin Chat Detail** (`chat-detail.html`):
```javascript
setInterval(() => {
    location.reload();
}, 3000); // 3 giây
```

---

## 📱 URLs

### Cho User
- Chat: `GET /chat` - Trang chat
- Gửi tin: `POST /chat/send` - Gửi tin nhắn

### Cho Admin
- Quản lý: `GET /admin/chat` - Danh sách chat
- Chi tiết: `GET /admin/chat/{userId}` - Chat chi tiết
- Gửi tin: `POST /admin/chat/{userId}/send` - Gửi tin nhắn

---

## ℹ️ Ghi Chú

- Tin nhắn không bị xóa, chỉ có thể đánh dấu đã đọc
- Mỗi user có cuộc chat riêng biệt với admin
- Admin có thể xem chat của tất cả user
- Tin nhắn được lưu trữ vĩnh viễn trong database

---

**Phiên bản**: 1.0.0  
**Ngày tạo**: 05/04/2026  
**Cập nhật cuối**: 05/04/2026
