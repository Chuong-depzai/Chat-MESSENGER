# MESSENGER DESKTOP - TCP CHAT APPLICATION

Đồ án Lập trình mạng: Ứng dụng chat Client–Server qua giao thức Socket TCP trên nền tảng JavaFX và MongoDB.

---

## 🌟 TÍNH NĂNG NỔI BẬT

- **Giao diện hiện đại**: Thiết kế theo phong cách Messenger & Telegram Desktop với bảng màu looked-up colors, hỗ trợ **Light & Dark Mode**.
- **Giao thức Socket TCP nhị phân**: Đóng gói dạng Frame hỗ trợ gửi nhận gói tin JSON, chia nhỏ file truyền tải (Chunked 64KB), gửi tin nhắn thoại (Voice note WAV), stream âm thanh đàm thoại thời gian thực và tự động gửi Heartbeat Ping giữ kết nối.
- **Cơ sở dữ liệu bền vững**: Tích hợp MongoDB với cơ chế chuyển đổi tự động sang **In-Memory Store** nếu không có database, đảm bảo demo không gián đoạn.
- **Bảng điều khiển Quản trị viên (Server Manager)**: Giám sát Uptime, RAM, kết nối trực tiếp, kick/ban người dùng, phát sóng thông báo broadcast toàn server.
- **Bảo mật**: Mật khẩu được băm an toàn bằng thuật toán **BCrypt** (12 rounds) với muối ngẫu nhiên.

---

## 📁 CẤU TRÚC DỰ ÁN

```text
org.example.ungdungchat
├── client
│   ├── app          # ClientApplication, Launcher
│   ├── controller   # LoginController, ChatController
│   ├── net          # ChatClient, ClientListener
│   ├── service      # AudioRecorder, AudioPlayer, NotificationService
│   └── ui           # MessageBubble, VoiceBubble, Avatar, AppDialog, ThemeManager, Icons, EmojiPicker
├── server
│   ├── app          # ServerApplication (Server Manager GUI)
│   ├── db           # MongoDBManager, UserRepository, ConversationRepository, MessageRepository, FriendRepository, AuditLogRepository
│   ├── handler      # AuthHandler, MessageHandler, ConversationHandler, UserHandler, CallHandler, AdminHandler
│   ├── net          # TCPServer, ClientSession, SessionManager, PacketRouter
│   └── security     # PasswordUtils (BCrypt)
└── shared
    ├── model        # User, Conversation, Message, CallSession, FriendRequest, Friendship
    └── protocol     # Protocol, EventType, Packet, Frame, FileChunk, ProtocolUtils
```

Xem tài liệu kiến trúc kỹ thuật chi tiết tại: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)

---

## 🚀 HƯỚNG DẪN KHỞI CHẠY

### 1. Yêu cầu hệ thống
- JDK 17 trở lên
- Apache Maven 3.6+
- MongoDB (cổng 27017, tùy chọn)

### 2. Biên dịch dự án
```powershell
mvn clean compile
```

### 3. Chạy Server
Mở terminal và chạy lệnh:
```powershell
mvn compile exec:java -Dexec.mainClass="org.example.ungdungchat.server.app.ServerApplication"
```
Cửa sổ **Messenger Server Manager** sẽ xuất hiện và lắng nghe trên cổng `8888`.

### 4. Chạy Client
Mở terminal mới và chạy:
```powershell
mvn compile exec:java -Dexec.mainClass="org.example.ungdungchat.client.app.Launcher"
```
*(Có thể chạy lệnh trên nhiều lần để mở 2 đến 3 client nhắn tin qua lại).*

---

## 🧪 CHẠY KIỂM THỬ TỰ ĐỘNG

Dự án bao gồm bộ kiểm thử tích hợp kết nối Socket thực tế `MessengerIntegrationTest`:
```powershell
mvn test
```
Bộ kiểm thử tự động kiểm tra luồng: Đăng ký → Đăng nhập → Gửi tin nhắn phòng chung → Kết bạn → Nhắn tin trực tiếp 1-1 → Sửa tin nhắn → Thả reaction → Thu hồi tin nhắn.
