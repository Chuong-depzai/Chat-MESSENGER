# KIẾN TRÚC HỆ THỐNG MESSENGER DESKTOP (SOCKET TCP & JAVAFX)

Tài liệu thiết kế kiến trúc kỹ thuật dành cho đồ án môn học Lập trình mạng.

---

## 1. SƠ ĐỒ PHÂN CHIA PACKAGE (PACKAGE ARCHITECTURE)

Ứng dụng được tổ chức theo mô hình tách biệt rõ ràng giữa Client, Server và Shared DTO/Protocol:

```mermaid
graph TD
    subgraph Shared["org.example.ungdungchat.shared"]
        Protocol["protocol (Protocol, EventType, Packet, Frame, ProtocolUtils)"]
        Model["model (User, Conversation, Message, CallSession, FriendRequest)"]
    end

    subgraph Client["org.example.ungdungchat.client"]
        ClientApp["app (ClientApplication, Launcher)"]
        ClientNet["net (ChatClient, ClientListener)"]
        ClientCtrl["controller (LoginController, ChatController)"]
        ClientUI["ui (MessageBubble, VoiceBubble, Avatar, AppDialog, ThemeManager, Icons, EmojiPicker)"]
        ClientSvc["service (AudioRecorder, AudioPlayer, NotificationService)"]
    end

    subgraph Server["org.example.ungdungchat.server"]
        ServerApp["app (ServerApplication)"]
        ServerNet["net (TCPServer, ClientSession, SessionManager, PacketRouter)"]
        ServerHdl["handler (AuthHandler, MessageHandler, ConversationHandler, UserHandler, CallHandler, AdminHandler)"]
        ServerDB["db (MongoDBManager, UserRepository, ConversationRepository, MessageRepository, FriendRepository, AuditLogRepository)"]
        ServerSec["security (PasswordUtils)"]
    end

    ClientNet --> Shared
    ClientCtrl --> ClientNet
    ClientCtrl --> ClientUI
    ClientCtrl --> ClientSvc
    ClientApp --> ClientCtrl

    ServerNet --> Shared
    ServerNet --> ServerHdl
    ServerHdl --> ServerDB
    ServerHdl --> ServerSec
    ServerApp --> ServerNet
```

---

## 2. BẢNG ĐẶC TẢ GIAO THỨC TRUYỀN THÔNG (TCP PROTOCOL SPECIFICATION)

Cấu trúc khung tin nhị phân (Frame):
- **4 Bytes**: Độ dài Payload (Big-Endian integer).
- **1 Byte**: Loại Frame (`0x01`: JSON Packet, `0x02`: File Chunk, `0x03`: Ping, `0x04`: Pong, `0x05`: Audio PCM).
- **N Bytes**: Dữ liệu Payload.

| Mã Lệnh (EventType) | Hướng gửi | Tham số đầu vào (Payload) | Dữ liệu phản hồi / Sự kiện đẩy | Mục đích |
| :--- | :--- | :--- | :--- | :--- |
| `AUTH_REGISTER` | Client → Server | `username`, `email`, `password`, `displayName` | `status: OK`, user object | Đăng ký tài khoản người dùng mới |
| `AUTH_LOGIN` | Client → Server | `identifier`, `password` | `status: OK`, `token`, user object | Đăng nhập hệ thống & cấp token |
| `AUTH_LOGOUT` | Client → Server | `token` | `status: OK` | Đăng xuất và huỷ session |
| `CONVERSATION_LIST`| Client → Server | Không | `status: OK`, danh sách conversations | Lấy danh sách phòng chat của user |
| `CONVERSATION_CREATE`| Client → Server| `type` (DIRECT/GROUP), `name`, `memberIds` | `status: OK`, conversation object | Mở chat 1-1 hoặc tạo nhóm mới |
| `MESSAGE_SEND` | Client → Server | `conversationId`, `content`, `messageType`, `clientMessageId` | `status: OK`, message object | Gửi tin nhắn văn bản / file / voice |
| `MESSAGE_RECEIVE` | Server → Client | message object | Không | Đẩy tin nhắn mới thời gian thực |
| `MESSAGE_HISTORY` | Client → Server | `conversationId`, `limit` | `status: OK`, danh sách messages | Tải lịch sử tin nhắn của hội thoại |
| `MESSAGE_EDIT` | Client ↔ Server | `messageId`, `content` | Broadcast tới các thành viên | Sửa nội dung tin nhắn đã gửi |
| `MESSAGE_RECALL` | Client ↔ Server | `messageId` | Broadcast tới các thành viên | Thu hồi tin nhắn |
| `MESSAGE_REACT` | Client ↔ Server | `messageId`, `emoji`, `action` (ADD/REMOVE) | Broadcast cập nhật reaction | Thả cảm xúc 👍, ❤️, 😂... |
| `TYPING_START/STOP`| Client ↔ Server| `conversationId` | Broadcast tới phòng chat | Hiển thị "X đang nhập..." |
| `FILE_CHUNK` (Frame)| Client ↔ Server| Nhị phân JSON FileChunk + 64KB Data | Tự động ghép file trên server | Truyền file lớn và voice note |
| `CALL_REQUEST` | Client ↔ Server | CallSession (`callerId`, `receiverId`) | Chuyển tiếp tới người nhận | Đổ chuông cuộc gọi thoại |
| `CALL_ACCEPT/REJECT`| Client ↔ Server| CallSession | Chuyển tiếp tới người gọi | Bắt đầu hoặc từ chối cuộc gọi |
| `CALL_AUDIO_DATA` | Client ↔ Server | 36B TargetUserId + Raw PCM 16kHz | Chuyển tiếp tới đối phương | Stream âm thanh đàm thoại 20ms |
| `SERVER_NOTICE` | Server → Client | `message` | Client hiển thị Toast/Popup | Thông báo broadcast từ quản trị |

---

## 3. SƠ ĐỒ TUẦN TỰ HOẠT ĐỘNG (SEQUENCE DIAGRAMS)

### 3.1. Luồng Đăng nhập (Authentication Flow)

```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant UI as LoginController (UI)
    participant Client as ChatClient
    participant Server as TCPServer / PacketRouter
    participant Auth as AuthHandler
    participant DB as MongoDB / UserRepository

    User->>UI: Nhập tài khoản + mật khẩu -> Bấm "Đăng nhập"
    UI->>Client: client.login(identifier, password)
    Client->>Server: Frame(TYPE_JSON, AUTH_LOGIN)
    Server->>Auth: route(AUTH_LOGIN)
    Auth->>DB: findByIdentifier(identifier)
    DB-->>Auth: Trả về User (chứa passwordHash)
    Auth->>Auth: PasswordUtils.verifyPassword(password, hash)
    alt Mật khẩu đúng
        Auth->>Server: Cấp token, đăng ký SessionManager
        Server-->>Client: Packet(OK, token, user)
        Client-->>UI: CompletableFuture.complete(user)
        UI->>User: Mở giao diện chính Messenger Desktop
    else Mật khẩu sai
        Auth-->>Client: Packet(ERROR, "Tài khoản hoặc mật khẩu không chính xác")
        Client-->>UI: Báo lỗi tiếng Việt
        UI->>User: Hiển thị thông báo lỗi trên form
    end
```

### 3.2. Luồng Gửi tin nhắn thời gian thực (Realtime Messaging Flow)

```mermaid
sequenceDiagram
    autonumber
    actor A as Người gửi (Client A)
    participant CA as ChatClient A
    participant S as TCPServer (SessionManager)
    participant H as MessageHandler
    participant DB as MessageRepository
    participant CB as ChatClient B
    actor B as Người nhận (Client B)

    A->>CA: Gõ nội dung -> Bấm Enter
    CA->>A: Append bubble tạm (trạng thái "…")
    CA->>S: Packet(MESSAGE_SEND, payload=Message)
    S->>H: handleMessageSend()
    H->>DB: save(Message) -> MongoDB
    H-->>CA: Packet(OK, sentMessage với ID)
    CA->>A: Cập nhật tick "✓" đã gửi
    H->>S: sessionManager.sendToUser(receiverId, MESSAGE_RECEIVE)
    S->>CB: Frame(TYPE_JSON, MESSAGE_RECEIVE)
    CB->>B: Platform.runLater(() -> appendMessageBubble())
    B->>CB: Đọc tin nhắn
    CB->>S: Packet(MESSAGE_READ)
    S->>CA: Packet(MESSAGE_READ)
    CA->>A: Cập nhật tick kép "✓✓" Đã xem
```

### 3.3. Luồng Gửi Tệp tin / Tin nhắn thoại phân mảnh (Chunked File Transfer)

```mermaid
sequenceDiagram
    autonumber
    actor A as Người gửi
    participant CA as ChatClient
    participant S as TCPServer
    participant Storage as File Storage (Ổ đĩa)
    participant B as Người nhận

    A->>CA: Chọn tệp gửi (hoặc dừng ghi âm voice WAV)
    loop Chia nhỏ file thành các chunk 64 KB
        CA->>S: Frame(TYPE_FILE_CHUNK, [FileChunk JSON + 64KB byte[]])
        S->>Storage: Ghi nối tiếp (append) vào server_storage/files
    end
    Note over S: Nhận đủ chunk cuối (chunkIndex == totalChunks - 1)
    S->>Storage: Đóng FileOutputStream, lưu metadata
    S->>A: Xác nhận file upload hoàn tất
    S->>B: Đẩy tin nhắn dạng TYPE_FILE / TYPE_VOICE
    B->>A: Nhìn thấy Card File có nút Tải / Bubble phát voice
```

### 3.4. Luồng Tạo Nhóm Chat Mới (Group Chat Creation)

```mermaid
sequenceDiagram
    autonumber
    actor Admin as Trưởng nhóm
    participant UI as ChatController / AppDialog
    participant Client as ChatClient
    participant S as Server
    participant CH as ConversationHandler
    participant DB as ConversationRepository
    participant M as Thành viên khác

    Admin->>UI: Bấm "+" -> Chọn "Tạo nhóm", chọn thành viên
    UI->>Client: createConversation(TYPE_GROUP, name, memberIds)
    Client->>S: Packet(CONVERSATION_CREATE)
    S->>CH: handleConversationCreate()
    CH->>CH: Validate: Tên không rỗng, thành viên >= 2
    CH->>DB: save(Conversation)
    CH-->>Client: Packet(OK, newGroupConversation)
    Client->>UI: Tải lại danh sách nhóm và mở chat ngay
    CH->>S: Broadcast sự kiện tạo nhóm tới các member online
    S->>M: Đẩy CONVERSATION_CREATE tới thành viên nhóm
```

---

## 4. SƠ ĐỒ THỰC THỂ CƠ SỞ DỮ LIỆU (DATABASE ER DIAGRAM)

```mermaid
erDiagram
    USERS {
        string _id PK "UUID người dùng"
        string username UK "Tên đăng nhập duy nhất"
        string email UK "Địa chỉ email"
        string password_hash "Chuỗi mã hoá mật khẩu BCrypt"
        string display_name "Tên hiển thị"
        string avatar_url "Đường dẫn ảnh đại diện"
        string bio "Tiểu sử cá nhân"
        string status "ONLINE | OFFLINE | AWAY | BANNED"
        date last_seen "Lần cuối hoạt động"
        boolean is_banned "Cờ khoá tài khoản"
        date created_at "Ngày tạo"
    }

    CONVERSATIONS {
        string _id PK "UUID hội thoại"
        string type "DIRECT (1-1) | GROUP (Nhóm) | PUBLIC"
        string name "Tên phòng chat hoặc tên bạn bè"
        string avatar_url "Ảnh đại diện nhóm"
        string created_by "ID người tạo"
        string last_message_snippet "Xem trước tin nhắn cuối"
        date last_message_at "Thời gian tin nhắn cuối"
        list member_ids "Danh sách các UUID thành viên"
        date created_at "Thời gian tạo phòng"
    }

    MESSAGES {
        string _id PK "UUID tin nhắn"
        string conversation_id FK "Liên kết tới CONVERSATIONS"
        string sender_id FK "Liên kết tới USERS"
        string sender_name "Tên người gửi tại thời điểm gửi"
        string sender_avatar "Avatar người gửi"
        string client_message_id UK "ID sinh tại client chống trùng"
        string message_type "TEXT | FILE | IMAGE | VOICE | SYSTEM"
        string content "Nội dung văn bản tin nhắn"
        string attachment_url "Đường dẫn file lưu trên server"
        string attachment_name "Tên file gốc"
        long attachment_size "Kích thước byte"
        string reply_to_id "ID tin nhắn được trích dẫn trả lời"
        boolean is_recalled "Tin nhắn đã thu hồi"
        boolean is_edited "Tin nhắn đã chỉnh sửa"
        string status "SENDING | DELIVERED | SEEN | FAILED"
        list seen_by_user_ids "Danh sách người đã xem"
        map reactions "Cảm xúc: { '❤️': [uid1, uid2] }"
        date created_at "Thời gian gửi tin"
    }

    FRIEND_REQUESTS {
        string _id PK "UUID yêu cầu kết bạn"
        string from_user_id FK "Người gửi lời mời"
        string to_user_id FK "Người nhận lời mời"
        string status "PENDING | ACCEPTED | REJECTED"
        date created_at "Thời gian tạo"
    }

    AUDIT_LOGS {
        string _id PK "UUID bản ghi nhật ký"
        string action "LOGIN | LOGOUT | BAN | KICK | SEND_FILE"
        string actor_id "ID người thực hiện"
        string target_id "ID đối tượng bị tác động"
        string detail "Mô tả chi tiết"
        string ip_address "Địa chỉ IP client"
        date timestamp "Thời điểm ghi log"
    }

    USERS ||--o{ MESSAGES : "gửi"
    CONVERSATIONS ||--o{ MESSAGES : "chứa"
    USERS ||--o{ FRIEND_REQUESTS : "gửi/nhận"
    USERS ||--o{ AUDIT_LOGS : "thực hiện"
```

---

## 5. HƯỚNG DẪN KHỞI CHẠY HỆ THỐNG (HOW TO RUN)

### 5.1. Yêu cầu môi trường
- **Java Development Kit (JDK)**: Phiên bản 17 trở lên.
- **Apache Maven**: Phiên bản 3.6 trở lên.
- **MongoDB**: Đang chạy trên `localhost:27017` (Nếu không có MongoDB, server sẽ tự động chuyển sang cơ chế lưu trữ đệm **In-Memory** mà không gây crash).

### 5.2. Chạy từ dòng lệnh (Maven CLI)

**Khởi động Server:**
```powershell
mvn compile exec:java -Dexec.mainClass="org.example.ungdungchat.server.app.ServerApplication"
```

**Khởi động Client:**
```powershell
mvn compile exec:java -Dexec.mainClass="org.example.ungdungchat.client.app.Launcher"
```

### 5.3. Chạy từ IntelliJ IDEA
Dự án đã được cấu hình sẵn các Run Configurations chuẩn:
1. `1. Run Server`: Chạy máy chủ `ServerApplication` (quản trị, socket port 8888).
2. `2. Run Client (Launcher)`: Chạy ứng dụng chat client `Launcher`. Có thể nhấn Run nhiều lần để mở 2-3 cửa sổ client thử nghiệm nhắn tin qua lại.
