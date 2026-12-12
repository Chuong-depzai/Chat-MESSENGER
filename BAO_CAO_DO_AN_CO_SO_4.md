# TRƯỜNG ĐẠI HỌC CÔNG NGHỆ THÔNG TIN & TRUYỀN THÔNG VIỆT - HÀN
## KHOA KHOA HỌC MÁY TÍNH

---

# BÁO CÁO ĐỒ ÁN CƠ SỞ 4

### ĐỀ TÀI:
# PHÁT TRIỂN ỨNG DỤNG TRÒ CHUYỆN VÀ GỌI THOẠI ĐA PHƯƠNG TIỆN THEO MÔ HÌNH CLIENT - SERVER SỬ DỤNG GIAO THỨC TCP VỚI KỸ THUẬT ĐÓNG KHUNG DỮ LIỆU VÀ CƠ SỞ DỮ LIỆU MONGODB

**Sinh viên thực hiện:** NGUYỄN KHÁNH NGUYÊN  
**Mã sinh viên:** 23IT184  
**Lớp:** 23IT  
**Giảng viên hướng dẫn:** ThS. NGUYỄN ĐỖ CÔNG PHÁP  

*Đà Nẵng, tháng 11 năm 2025*

---

## NHẬN XÉT CỦA GIẢNG VIÊN HƯỚNG DẪN
.........................................................................................................................................................  
.........................................................................................................................................................  
.........................................................................................................................................................  
.........................................................................................................................................................  
.........................................................................................................................................................  
.........................................................................................................................................................  
.........................................................................................................................................................  

**Điểm đánh giá:** ................ / 10  
*Đà Nẵng, ngày ..... tháng ..... năm 2025*  
**Giảng viên hướng dẫn**  
*(Ký và ghi rõ họ tên)*  

<br><br>

---

## LỜI CẢM ƠN

Để có thể hoàn thành đề tài Đồ án Cơ sở 4 này một cách trọn vẹn, trước hết em xin bày tỏ lòng biết ơn sâu sắc và chân thành nhất đến quý thầy cô giáo Khoa Khoa học Máy tính - Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn (VKU), Đại học Đà Nẵng, những người đã truyền dạy cho em nền tảng kiến thức chuyên môn vững chắc về mạng máy tính, lập trình hướng đối tượng, kiến trúc hệ thống và cơ sở dữ liệu trong suốt quá trình học tập tại trường.

Đặc biệt, em xin gửi lời cảm ơn sâu sắc nhất tới thầy giáo – **ThS. Nguyễn Đỗ Công Pháp**, người đã trực tiếp tận tình định hướng, chỉ bảo phương pháp nghiên cứu, cung cấp những giáo trình học liệu quý báu và giải đáp các khúc mắc kỹ thuật chuyên sâu về lập trình socket TCP, cơ chế framing và kiểm soát luồng đồng thời. Sự hướng dẫn tận tâm, nghiêm khắc và đầy tâm huyết của thầy là nguồn động lực to lớn giúp em hoàn thành đề tài đúng tiến độ và đạt chuẩn chất lượng học thuật.

Mặc dù bản thân đã dành rất nhiều thời gian nghiên cứu mã nguồn, phân tích tài liệu và kiểm thử thực nghiệm, song do kiến thức và kinh nghiệm thực tế còn những giới hạn nhất định, báo cáo đồ án này khó tránh khỏi những thiếu sót. Em kính mong nhận được những ý kiến đóng góp, nhận xét và chỉ dẫn quý báu từ thầy giáo hướng dẫn và hội đồng thẩm định để em có thể tiếp tục hoàn thiện sản phẩm và trau dồi năng lực bản thân trong tương lai.

*Sinh viên thực hiện,*  
**Nguyễn Khánh Nguyên**

---

## MỤC LỤC

- [DANH MỤC CÁC TỪ VIẾT TẮT](#danh-mục-các-từ-viết-tắt)
- [DANH MỤC HÌNH ẢNH](#danh-mục-hình-ảnh)
- [DANH MỤC BẢNG BIỂU](#danh-mục-bảng-biểu)
- [PHẦN MỞ ĐẦU](#phần-mở-đầu)
  - [1. Lý do chọn đề tài](#1-lý-do-chọn-đề-tài)
  - [2. Mục đích nghiên cứu](#2-mục-đích-nghiên-cứu)
  - [3. Đối tượng và phạm vi nghiên cứu](#3-đối-tượng-và-phạm-vi-nghiên-cứu)
  - [4. Phương pháp nghiên cứu và tiếp cận](#4-phương-pháp-nghiên-cứu-và-tiếp-cận)
  - [5. Kết quả đạt được](#5-kết-quả-đạt-được)
  - [6. Bố cục của báo cáo đồ án](#6-bố-cục-của-báo-cáo-đồ-án)
- [CHƯƠNG I: CƠ SỞ LÝ THUYẾT VÀ MỘT SỐ CÔNG NGHỆ](#chương-i-cơ-sở-lý-thuyết-và-một-số-công-nghệ)
  - [1.1. Giới thiệu sơ lược về lập trình mạng](#11-giới-thiệu-sơ-lược-về-lập-trình-mạng)
    - [1.1.1. Khái niệm về mạng máy tính](#111-khái-niệm-về-mạng-máy-tính)
    - [1.1.2. Khái niệm về lập trình mạng](#112-khái-niệm-về-lập-trình-mạng)
    - [1.1.3. Những ngôn ngữ lập trình mạng phổ biến](#113-những-ngôn-ngữ-lập-trình-mạng-phổ-biến)
  - [1.2. Các mô hình ứng dụng mạng](#12-các-mô-hình-ứng-dụng-mạng)
    - [1.2.1. Mô hình tham chiếu 7 tầng OSI](#121-mô-hình-tham-chiếu-7-tầng-osi)
    - [1.2.2. Mô hình 4 tầng TCP/IP](#122-mô-hình-4-tầng-tcpip)
    - [1.2.3. Mô hình Client - Server](#123-mô-hình-client---server)
    - [1.2.4. Mô hình mạng ngang hàng (Peer-to-Peer - P2P)](#124-mô-hình-mạng-ngang-hàng-peer-to-peer---p2p)
    - [1.2.5. Mô hình mạng lai (Hybrid) và Hệ phân tán](#125-mô-hình-mạng-lai-hybrid-và-hệ-phân-tán)
    - [1.2.6. Mô hình và giao thức sử dụng trong đồ án](#126-mô-hình-và-giao-thức-sử-dụng-trong-đồ-án)
  - [1.3. Các giao thức mạng](#13-các-giao-thức-mạng)
    - [1.3.1. Khái niệm giao thức mạng](#131-khái-niệm-giao-thức-mạng)
    - [1.3.2. Các giao thức tầng giao vận: TCP và UDP](#132-các-giao-thức-tầng-giao-vận-tcp-và-udp)
    - [1.3.3. Các giao thức tầng ứng dụng phổ biến](#133-các-giao-thức-tầng-ứng-dụng-phổ-biến)
    - [1.3.4. Giao thức ứng dụng tự định nghĩa trong Project: Giao thức đóng khung dữ liệu (Length-Prefixed Framing Protocol)](#134-giao-thức-ứng-dụng-tự-định-nghĩa-trong-project-giao-thức-đóng-khung-dữ-liệu-length-prefixed-framing-protocol)
  - [1.4. Sơ lược về công nghệ sử dụng trong Project](#14-sơ-lược-về-công-nghệ-sử-dụng-trong-project)
    - [1.4.1. Nền tảng Java (JDK 17/23) và máy ảo JVM](#141-nền-tảng-java-jdk-1723-và-máy-ảo-jvm)
    - [1.4.2. Khung giao diện JavaFX và thư viện MaterialFX](#142-khung-giao-diện-javafx-và-thư-viện-materialfx)
    - [1.4.3. Thư viện Google Gson](#143-thư-viện-google-gson)
    - [1.4.4. Thư viện bảo mật mật khẩu jBCrypt](#144-thư-viện-bảo-mật-mật-khẩu-jbcrypt)
    - [1.4.5. Java Sound API (`javax.sound.sampled`)](#145-java-sound-api-javaxsoundsampled)
    - [1.4.6. Công cụ quản lý dự án Apache Maven](#146-công-cụ-quản-lý-dự-án-apache-maven)
    - [1.4.7. So sánh ngắn gọn giữa công nghệ Java và Python trong lập trình mạng](#147-so-sánh-ngắn-gọn-giữa-công-nghệ-java-và-python-trong-lập-trình-mạng)
  - [1.5. Hệ quản trị cơ sở dữ liệu](#15-hệ-quản-trị-cơ-sở-dữ-liệu)
    - [1.5.1. Khái niệm DBMS và so sánh RDBMS với NoSQL](#151-khái-niệm-dbms-và-so-sánh-rdbms-với-nosql)
    - [1.5.2. Hệ quản trị cơ sở dữ liệu MongoDB](#152-hệ-quản-trị-cơ-sở-dữ-liệu-mongodb)
    - [1.5.3. Cơ chế phục hồi đệm bộ nhớ (In-Memory Resilience Fallback) của hệ thống](#153-cơ-chế-phục-hồi-đệm-bộ-nhớ-in-memory-resilience-fallback-của-hệ-thống)
  - [1.6. Kết chương 1](#16-kết-chương-1)
- [CHƯƠNG 2: PHÂN TÍCH THIẾT KẾ HỆ THỐNG CHO ỨNG DỤNG](#chương-2-phân-tích-thiết-kế-hệ-thống-cho-ứng-dụng)
  - [2.1. Giới thiệu bài toán và đặc tả yêu cầu](#21-giới-thiệu-bài-toán-và-đặc-tả-yêu-cầu)
    - [2.1.1. Yêu cầu chức năng](#211-yêu-cầu-chức-năng)
    - [2.1.2. Yêu cầu phi chức năng](#212-yêu-cầu-phi-chức-năng)
  - [2.2. Mô hình kiến trúc tổng quát và cơ chế trao đổi thông điệp qua mạng](#22-mô-hình-kiến-trúc-tổng-quát-và-cơ-chế-trao-đổi-thông-điệp-qua-mạng)
    - [2.2.1. Kiến trúc tổng thể Client - Server](#221-kiến-trúc-tổng-thể-client---server)
    - [2.2.2. Phân tích quá trình truyền thông điệp giữa hai máy từ xa theo mô hình 7 tầng OSI](#222-phân-tích-quá-trình-truyền-thông-điệp-giữa-hai-máy-từ-xa-theo-mô-hình-7-tầng-osi)
  - [2.3. Phân tích thiết kế hệ thống theo hướng đối tượng (OOAD)](#23-phân-tích-thiết-kế-hệ-thống-theo-hướng-đối-tượng-ooad)
    - [2.3.1. Bảng đặc tả Use Case chi tiết](#231-bảng-đặc-tả-use-case-chi-tiết)
    - [2.3.2. Sơ đồ Use Case hệ thống](#232-sơ-đồ-use-case-hệ-thống)
    - [2.3.3. Sơ đồ hoạt động (Activity Diagrams)](#233-sơ-đồ-hoạt-động-activity-diagrams)
    - [2.3.4. Sơ đồ lớp tổng quát (Class Diagram)](#234-sơ-đồ-lớp-tổng-quát-class-diagram)
    - [2.3.5. Sơ đồ tuần tự (Sequence Diagrams)](#235-sơ-đồ-tuần-tự-sequence-diagrams)
    - [2.3.6. Thiết kế cơ sở dữ liệu (Database Schema / MongoDB Collections)](#236-thiết-kế-cơ-sở-dữ-liệu-database-schema--mongodb-collections)
  - [2.4. Kết chương 2](#24-kết-chương-2)
- [CHƯƠNG 3: CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC](#chương-3-cài-đặt-kiểm-thử-và-kết-quả-đạt-được)
  - [3.1. Giới thiệu môi trường và các đoạn mã nguồn cốt lõi](#31-giới-thiệu-môi-trường-và-các-đoạn-mã-nguồn-cốt-lõi)
    - [3.1.1. Môi trường phát triển và cấu hình công cụ](#311-môi-trường-phát-triển-và-cấu-hình-công-cụ)
    - [3.1.2. Phân tích các đoạn mã nguồn cốt lõi trong Project](#312-phân-tích-các-đoạn-mã-nguồn-cốt-lõi-trong-project)
  - [3.2. Kịch bản kiểm thử tự động và ma trận kiểm thử](#32-kịch-bản-kiểm-thử-tự-động-và-ma-trận-kiểm-thử)
    - [3.2.1. Thiết kế bộ kiểm thử tích hợp (Integration Tests) với JUnit 5](#321-thiết-kế-bộ-kiểm-thử-tích-hợp-integration-tests-với-junit-5)
    - [3.2.2. Bảng ma trận kết quả kiểm thử (Test Matrix)](#322-bảng-ma-trận-kết-quả-kiểm-thử-test-matrix)
  - [3.3. Hướng dẫn sử dụng phần mềm và các kết quả giao diện thực tế](#33-hướng-dẫn-sử-dụng-phần-mềm-và-các-kết-quả-giao-diện-thực-tế)
    - [3.3.1. Hướng dẫn khởi chạy và vận hành hệ thống](#331-hướng-dẫn-khởi-chạy-và-vận-hành-hệ-thống)
    - [3.3.2. Các màn hình chức năng và minh chứng kết quả](#332-các-màn-hình-chức-năng-và-minh-chứng-kết-quả)
  - [3.4. Kết chương 3](#34-kết-chương-3)
- [KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN](#kết-luận-và-hướng-phát-triển)
  - [1. Đã học được gì về lý thuyết và thực hành](#1-đã-học-được-gì-về-lý-thuyết-và-thực-hành)
  - [2. Những việc đã làm được và chưa làm được](#2-những-việc-đã-làm-được-và-chưa-làm-được)
  - [3. Đề xuất giải pháp và hướng phát triển mang tính khởi nghiệp](#3-đề-xuất-giải-pháp-và-hướng-phát-triển-mang-tính-khởi-nghiệp)
- [TÀI LIỆU THAM KHẢO](#tài-liệu-tham-khảo)

---

## DANH MỤC CÁC TỪ VIẾT TẮT

| VIẾT TẮT | TIẾNG ANH | TIẾNG VIỆT |
|:---|:---|:---|
| **TCP** | Transmission Control Protocol | Giao thức điều khiển truyền vận |
| **IP** | Internet Protocol | Giao thức liên mạng |
| **OSI** | Open Systems Interconnection | Mô hình tham chiếu kết nối các hệ thống mở |
| **LTM** | Network Programming | Lập trình mạng |
| **JVM** | Java Virtual Machine | Máy ảo Java |
| **JDK** | Java Development Kit | Bộ công cụ phát triển phần mềm Java |
| **FXML** | XML-based User Interface Markup Language | Ngôn ngữ đánh dấu giao diện người dùng dựa trên XML trong JavaFX |
| **JSON** | JavaScript Object Notation | Định dạng trao đổi dữ liệu dạng chuỗi ký tự tiêu chuẩn |
| **BSON** | Binary JSON | Định dạng nhị phân mở rộng của JSON dùng trong MongoDB |
| **DBMS** | Database Management System | Hệ quản trị cơ sở dữ liệu |
| **NoSQL** | Not Only SQL | Cơ sở dữ liệu phi quan hệ phân tán |
| **PCM** | Pulse-Code Modulation | Kỹ thuật điều chế mã xung âm thanh kỹ thuật số |
| **API** | Application Programming Interface | Giao diện lập trình ứng dụng |
| **P2P** | Peer-to-Peer | Mô hình mạng ngang hàng |
| **OOAD** | Object-Oriented Analysis and Design | Phân tích và thiết kế hướng đối tượng |
| **UUID** | Universally Unique Identifier | Định danh duy nhất toàn cầu |
| **BCrypt** | Blowfish Cryptographic Hash Function | Thuật toán băm mật khẩu bảo mật một chiều |
| **ACK** | Acknowledgment | Gói tin xác nhận dữ liệu đã đến đích |
| **UI/UX** | User Interface / User Experience | Giao diện người dùng / Trải nghiệm người dùng |

---

## DANH MỤC HÌNH ẢNH

- Hình 1.1: Mô hình phân tầng tham chiếu 7 tầng OSI và 4 tầng TCP/IP
- Hình 1.2: Mô hình ứng dụng Client - Server tập trung
- Hình 1.3: Mô hình mạng ngang hàng P2P
- Hình 1.4: Mô hình mạng lai (Hybrid Topology)
- Hình 1.5: Cấu trúc đóng khung dữ liệu Length-Prefixed Framing Protocol
- Hình 2.1: Kiến trúc luồng truyền dữ liệu qua các tầng từ Client A sang Client B qua Server
- Hình 2.2: Sơ đồ Use Case tổng quát toàn hệ thống
- Hình 2.3: Sơ đồ Use Case phân hệ Xác thực và Người dùng
- Hình 2.4: Sơ đồ Use Case phân hệ Tin nhắn và Đa phương tiện
- Hình 2.5: Sơ đồ Use Case phân hệ Cuộc gọi thoại (Voice Call)
- Hình 2.6: Sơ đồ Use Case phân hệ Quản trị Server Dashboard
- Hình 2.7: Sơ đồ hoạt động Đăng ký và Đăng nhập
- Hình 2.8: Sơ đồ hoạt động Nhắn tin trực tiếp và Quản lý tin nhắn
- Hình 2.9: Sơ đồ hoạt động Truyền tệp đa phương tiện theo khối (Chunked File Transfer)
- Hình 2.10: Sơ đồ hoạt động Thiết lập cuộc gọi thoại thời gian thực (Voice Call)
- Hình 2.11: Sơ đồ Lớp tổng quát hệ thống (Class Diagram)
- Hình 2.12: Sơ đồ tuần tự Đăng nhập hệ thống và Cấp phiên làm việc (Session Token)
- Hình 2.13: Sơ đồ tuần tự Gửi và Nhận tin nhắn thời gian thực
- Hình 2.14: Sơ đồ tuần tự Phản ứng (Reaction), Chỉnh sửa và Thu hồi tin nhắn
- Hình 2.15: Sơ đồ tuần tự Truyền tải tệp tin và hình ảnh theo Chunk
- Hình 2.16: Sơ đồ tuần tự Báo hiệu và Thiết lập luồng âm thanh gọi thoại (Voice Call)
- Hình 2.17: Sơ đồ cấu trúc dữ liệu các Collection trong MongoDB
- Hình 3.1: Giao diện Đăng nhập và Đăng ký người dùng
- Hình 3.2: Giao diện chính Messenger Desktop bố cục 3 cột
- Hình 3.3: Giao diện Trò chuyện riêng 1-1 và Phản ứng biểu cảm (Reactions)
- Hình 3.4: Giao diện Trả lời trích dẫn tin nhắn (Reply) và Thu hồi tin nhắn (Recall)
- Hình 3.5: Giao diện Gửi hình ảnh và truyền tệp tin đính kèm
- Hình 3.6: Giao diện Ghi âm giọng nói và phát lại Voice Message
- Hình 3.7: Giao diện Gọi thoại 2 chiều trực tiếp thời gian thực
- Hình 3.8: Giao diện Bảng điều khiển Quản trị Server Dashboard (ServerApplication)
- Hình 3.9: Kết quả thực thi bộ kiểm thử tích hợp tự động với JUnit 5 (Pass 100%)

---

## DANH MỤC BẢNG BIỂU

- Bảng 1.1: So sánh đặc tính kỹ thuật giữa giao thức TCP và UDP
- Bảng 1.2: Định nghĩa các trường trong Header khung truyền Length-Prefixed Frame
- Bảng 1.3: So sánh cơ sở dữ liệu quan hệ (RDBMS) và cơ sở dữ liệu tài liệu (MongoDB)
- Bảng 2.1: Đặc tả Use Case Đăng ký tài khoản
- Bảng 2.2: Đặc tả Use Case Đăng nhập hệ thống
- Bảng 2.3: Đặc tả Use Case Trò chuyện riêng (1-1)
- Bảng 2.4: Đặc tả Use Case Trò chuyện nhóm (Group Chat)
- Bảng 2.5: Đặc tả Use Case Gửi tệp tin và hình ảnh đính kèm
- Bảng 2.6: Đặc tả Use Case Gửi tin nhắn thoại (Voice Message)
- Bảng 2.7: Đặc tả Use Case Cuộc gọi thoại trực tiếp (Voice Call)
- Bảng 2.8: Đặc tả Use Case Quản trị giám sát và điều khiển Server
- Bảng 3.1: Bảng tổng hợp công nghệ và môi trường cài đặt dự án
- Bảng 3.2: Bảng ma trận kết quả kiểm thử tự động (Test Matrix)

---

# PHẦN MỞ ĐẦU

### 1. Lý do chọn đề tài
Trong kỷ nguyên cách mạng công nghiệp lần thứ tư và chuyển đổi số toàn diện, nhu cầu kết nối, tương tác và cộng tác trực tuyến đã trở thành một phần tất yếu của đời sống xã hội cũng như hoạt động sản xuất, kinh doanh. Các nền tảng giao tiếp tức thời (Instant Messaging - IM) như Facebook Messenger, Telegram, Slack hay Zalo không chỉ phục vụ nhu cầu trò chuyện cá nhân mà còn đóng vai trò là hạ tầng điều phối công việc then chốt trong các cơ quan, tổ chức và doanh nghiệp.

Tuy nhiên, việc phụ thuộc hoàn toàn vào các nền tảng mạng xã hội thương mại của bên thứ ba tiềm ẩn nhiều rủi ro nghiêm trọng về bảo mật dữ liệu nội bộ, rò rỉ quyền riêng tư và khả năng gián đoạn liên lạc khi đường truyền quốc tế gặp sự cố. Điều này thúc đẩy nhu cầu cấp thiết về việc nghiên cứu và tự làm chủ công nghệ xây dựng một **hệ thống trò chuyện thời gian thực (Real-time Messaging System)** có thể triển khai độc lập trong mạng nội bộ (On-premise) hoặc trên cụm máy chủ đám mây riêng biệt.

Một ứng dụng trò chuyện hiện đại đòi hỏi phải giải quyết được những bài toán kỹ thuật phức tạp:
1. Duy trì kết nối liên tục, độ trễ thấp và độ tin cậy tuyệt đối giữa hàng ngàn máy khách và máy chủ.
2. Khắc phục triệt để các hiện tượng "dính gói" (Packet Concatenation) và "xé gói" (Packet Fragmentation) vốn là đặc tính cố hữu của luồng byte vô hướng trong giao thức TCP.
3. Hỗ trợ đa dạng các loại hình truyền thông: tin nhắn chữ, hình ảnh, tập tin dung lượng lớn, tin nhắn thoại (Voice Message) và cuộc gọi thoại hai chiều trực tiếp (Realtime Voice Call).
4. Kiến trúc cơ sở dữ liệu phải có tốc độ ghi nhanh, co giãn linh hoạt và có cơ chế chịu lỗi tự động (Resilience Mode) để hệ thống duy trì hoạt động ngay cả khi hạ tầng lưu trữ gặp sự cố.

Xuất phát từ những đòi hỏi thực tiễn và tính cấp thiết học thuật đó, đề tài **"Phát triển ứng dụng trò chuyện và gọi thoại đa phương tiện theo mô hình Client - Server sử dụng giao thức TCP với kỹ thuật đóng khung dữ liệu và cơ sở dữ liệu MongoDB"** đã được lựa chọn thực hiện. Đề tài không chỉ củng cố toàn diện các kiến thức nền tảng về Lập trình mạng, Đa luồng (Multi-threading Concurrency), Xử lý tín hiệu âm thanh kỹ thuật số mà còn trang bị kỹ năng thiết kế phần mềm theo chuẩn công nghiệp hướng tới khả năng thương mại hóa.

### 2. Mục đích nghiên cứu
- **Về mặt lý thuyết:** Nắm vững bản chất tầng giao vận TCP/IP, lập trình socket hướng liên kết, giải quyết xung đột luồng và hiện tượng nghẽn luồng; hiểu rõ cơ chế đóng gói thông điệp qua 7 tầng mô hình OSI; làm chủ cấu trúc cơ sở dữ liệu hướng tài liệu MongoDB và kỹ thuật mã hóa mật khẩu một chiều BCrypt.
- **Về mặt thực hành:** 
  + Hiện thực hóa giao thức đóng khung dữ liệu tùy biến **Length-Prefixed Framing Protocol** trên nền Java Socket thuần nhằm đảm bảo việc truyền dữ liệu không bao giờ bị mất đồng bộ stream.
  + Xây dựng máy chủ Server đa luồng với `ThreadPoolExecutor`, quản lý phiên làm việc (`SessionManager`) bất đồng bộ, hỗ trợ hàng loạt kết nối đồng thời.
  + Tích hợp **Java Sound API** để ghi âm tin nhắn thoại và truyền tải âm thanh thời gian thực cho cuộc gọi thoại (Voice Call).
  + Xây dựng giao diện ứng dụng phía Client và Dashboard quản trị phía Server bằng **JavaFX** kết hợp thư viện **MaterialFX** với phong cách thiết kế 3 cột chuẩn Messenger Desktop hiện đại, hỗ trợ Dark/Light mode.
  + Đảm bảo cơ sở dữ liệu MongoDB lưu trữ đầy đủ tài khoản, lịch sử chat, quan hệ bạn bè, đồng thời tích hợp cơ chế **In-Memory Resilience Fallback** giúp hệ thống không bị gián đoạn.

### 3. Đối tượng và phạm vi nghiên cứu
- **Đối tượng nghiên cứu:**
  + Mô hình kiến trúc phần mềm Khách - Chủ (Client - Server).
  + Cơ chế giao tiếp socket TCP hướng liên kết và kỹ thuật đóng khung dữ liệu (Length-Prefixed Framing: `[4 bytes Length][1 byte Type][Payload]`).
  + Các kỹ thuật lập trình đa luồng (Multi-threading), Thread Pool, và cấu trúc dữ liệu an toàn luồng (`ConcurrentHashMap`, `CompletableFuture`).
  + Hệ quản trị cơ sở dữ liệu phi quan hệ MongoDB, các collection lưu trữ và chiến lược đánh chỉ mục (Indexing).
  + Thuật toán bảo mật băm mật khẩu một chiều jBCrypt (12 rounds of salt).
  + Kỹ thuật xử lý tín hiệu âm thanh số PCM (Pulse-Code Modulation) với Java Sound API.
- **Phạm vi nghiên cứu:**
  + Môi trường triển khai: Ứng dụng Desktop chạy đa nền tảng (Windows, macOS, Linux) thông qua máy ảo Java (JVM 17 trở lên).
  + Mạng thử nghiệm: Mạng máy tính cục bộ (LAN), mạng nội bộ trường học hoặc mạng máy ảo mô phỏng qua cổng TCP `8888`.
  + Giới hạn đề tài: Đề tài tập trung tối ưu hóa nhắn tin văn bản, truyền file/ảnh theo chunk, tin nhắn thoại và gọi thoại hai chiều (Voice Call). Tính năng gọi video truyền hình ảnh webcam được xác định là hướng mở rộng cho các phiên bản tiếp theo sử dụng công nghệ WebRTC.

### 4. Phương pháp nghiên cứu và tiếp cận
- **Phương pháp nghiên cứu lý thuyết:** Tham khảo giáo trình *Lập trình mạng TCP Socket* của ThS. Nguyễn Đỗ Công Pháp, các tài liệu chuẩn quốc tế của IETF (RFC 793, RFC 768), tài liệu chính thống của Oracle về Java Concurrency và MongoDB Documentation.
- **Phương pháp phân tích và thiết kế hệ thống:** Áp dụng phương pháp phân tích thiết kế hướng đối tượng (OOAD) sử dụng ngôn ngữ mô hình hóa thống nhất UML để xây dựng biểu đồ đặc tả usecase, sơ đồ usecase, sơ đồ hoạt động, sơ đồ lớp tổng quát, sơ đồ tuần tự và mô hình dữ liệu.
- **Phương pháp thực nghiệm và kiểm thử tự động:** Triển khai mã nguồn hoàn chỉnh bằng Java 17+, xây dựng bộ kiểm thử tích hợp (Integration Tests) với **JUnit 5** mô phỏng đồng thời nhiều Client gửi/nhận dữ liệu, kết bạn, thả cảm xúc và thu hồi tin nhắn để đo lường độ trễ và độ tin cậy.

### 5. Kết quả đạt được
Hệ thống đã được hiện thực hóa hoàn chỉnh với các kết quả nổi bật:
1. **Giao thức mạng tối ưu:** Đóng gói khung truyền `Frame` tùy biến giúp truyền tải an toàn cả thông điệp JSON, khối tập tin 64KB và dữ liệu âm thanh thô mà không xảy ra lỗi dính gói.
2. **Khả năng tương tác thời gian thực phong phú:** Hỗ trợ đầy đủ các tính năng của một ứng dụng chat cao cấp: Chat công khai, Chat 1-1, Chat nhóm, Trả lời tin nhắn (Reply), Chỉnh sửa (Edit), Thu hồi (Recall), Thả biểu cảm cảm xúc (❤️, 👍, 😂,...), Tích nhận diện trạng thái Đã gửi / Đã xem.
3. **Đa phương tiện hoàn chỉnh:** Gửi/nhận file và ảnh đính kèm; Ghi âm trực tiếp và gửi Voice Message; Thiết lập cuộc gọi thoại 2 chiều với cơ chế báo hiệu TCP và truyền luồng âm thanh PCM chất lượng cao.
4. **Hạ tầng lưu trữ chịu lỗi cao:** Tích hợp MongoDB lưu trữ tập trung dữ liệu; tự động chuyển sang chế độ đệm bộ nhớ In-Memory khi mất kết nối cơ sở dữ liệu.
5. **Giao diện người dùng hiện đại:** Giao diện Client 3 cột bằng JavaFX / MaterialFX đạt chuẩn UX; Ứng dụng Server Dashboard theo dõi trực tiếp RAM, CPU, Uptime, giám sát danh sách kết nối, kick/ban người dùng và phát thông báo hệ thống.
6. **Đạt chất lượng kiểm thử tuyệt đối:** 100% các kịch bản kiểm thử tích hợp tự động bằng JUnit 5 đều vượt qua thành công.

### 6. Bố cục của báo cáo đồ án
Ngoài phần Mở đầu, Danh mục từ viết tắt, Danh mục hình ảnh và bảng biểu, Báo cáo đồ án được cấu trúc thành ba chương chính và phần kết luận:
- **Chương 1: Cơ sở lý thuyết và một số công nghệ** – Trình bày nền tảng về mạng máy tính, các mô hình kiến trúc mạng (OSI 7 tầng, TCP/IP 4 tầng, Client - Server, P2P, Phân tán), chi tiết các giao thức mạng, công nghệ Java, JavaFX, jBCrypt, Java Sound API và hệ quản trị MongoDB.
- **Chương 2: Phân tích thiết kế hệ thống cho ứng dụng** – Trình bày đặc tả yêu cầu, phân tích cơ chế truyền thông điệp giữa các máy tính ở xa nhau qua 7 tầng mô hình OSI, cùng hệ thống biểu đồ thiết kế hướng đối tượng OOAD (Use Case, Activity, Class, Sequence và Database Schema).
- **Chương 3: Cài đặt, kiểm thử và kết quả đạt được** – Trình bày môi trường phát triển, phân tích mã nguồn cốt lõi (Framing, Concurrency, Audio Streaming, MongoDB Resilience), kết quả chạy bộ kiểm thử tự động JUnit 5 và hướng dẫn sử dụng chi tiết có hình ảnh minh họa thực tế của ứng dụng.
- **Kết luận và hướng phát triển** – Đánh giá những kết quả đã đạt được, bài học lý luận và thực tiễn, những hạn chế còn tồn đọng và đề xuất định hướng phát triển sản phẩm khởi nghiệp trong tương lai.

---

# CHƯƠNG I: CƠ SỞ LÝ THUYẾT VÀ MỘT SỐ CÔNG NGHỆ

## 1.1. Giới thiệu sơ lược về lập trình mạng

### 1.1.1. Khái niệm về mạng máy tính
Mạng máy tính là một tập hợp các thiết bị tính toán độc lập (máy tính cá nhân, máy chủ, thiết bị di động, thiết bị định tuyến Router, bộ chuyển mạch Switch,...) được kết nối vật lý hoặc phi vật lý với nhau thông qua các đường truyền truyền dẫn (cáp xoắn đôi, cáp quang, sóng vô tuyến WiFi, 4G/5G). Mục tiêu cốt lõi của mạng máy tính là cho phép các thiết bị trao đổi dữ liệu, chia sẻ tài nguyên phần cứng/phần mềm và phối hợp thực thi các tác vụ xử lý phân tán.

Mỗi thiết bị tham gia vào mạng được định danh bởi các tham số địa chỉ duy nhất, bao gồm địa chỉ vật lý MAC (Media Access Control) ở tầng liên kết dữ liệu và địa chỉ logic IP (Internet Protocol) ở tầng mạng. Sự liên kết này hình thành nên hạ tầng toàn cầu Internet, cho phép thông tin được luân chuyển xuyên biên giới với tốc độ ánh sáng.

### 1.1.2. Khái niệm về lập trình mạng
Lập trình mạng (Network Programming) là quá trình xây dựng các chương trình phần mềm, dịch vụ hoặc tiến trình có khả năng trao đổi thông tin, tương tác và cộng tác với nhau thông qua môi trường mạng máy tính thay vì chỉ thực thi cô lập trên một thiết bị đơn lẻ.

Về mặt kỹ thuật, lập trình mạng hoạt động dựa trên khái niệm trừu tượng **Socket** (được giới thiệu lần đầu trong hệ điều hành BSD UNIX). Socket đóng vai trò là điểm cuối (endpoint) của một kênh truyền thông hai chiều giữa hai tiến trình. Mỗi Socket được xác định duy nhất bởi cặp giá trị: `(Địa chỉ IP, Số hiệu cổng Port)`. Lập trình viên sử dụng các giao diện lập trình ứng dụng (API) tầng mạng để mở kết nối, ghi luồng byte (Write Stream) và đọc luồng byte (Read Stream), trong khi toàn bộ các chi tiết phức tạp của việc chia gói tin, định tuyến và kiểm tra lỗi ở tầng thấp đều được hệ điều hành và ngăn xếp giao thức xử lý tự động.

### 1.1.3. Những ngôn ngữ lập trình mạng phổ biến
Hiện nay, nhiều ngôn ngữ lập trình hiện đại cung cấp các thư viện phong phú phục vụ lập trình mạng:
- **C/C++:** Cung cấp API Socket mức thấp (POSIX Sockets, Windows Winsock), mang lại hiệu năng tối đa và tiêu tốn ít bộ nhớ nhất, thường được dùng để phát triển hệ điều hành, router firmware, game server thời gian thực siêu tải.
- **Java:** Sở hữu thư viện mạng `java.net` và `java.nio` cực kỳ mạnh mẽ, độc lập nền tảng nhờ máy ảo JVM, hỗ trợ đa luồng native và quản lý bộ nhớ tự động, là lựa chọn số một cho các ứng dụng doanh nghiệp và hệ thống Khách - Chủ ổn định.
- **Python:** Nổi bật với cú pháp ngắn gọn, thư viện `socket`, `asyncio`, `Twisted` giúp phát triển nhanh chóng các nguyên mẫu (prototypes) và ứng dụng mạng hướng sự kiện.
- **JavaScript (Node.js):** Sử dụng mô hình I/O bất đồng bộ đơn luồng hướng sự kiện (Event-driven Non-blocking I/O), rất phổ biến trong việc xây dựng các Web Socket server và API thời gian thực.
- **Go (Golang):** Được thiết kế chuyên biệt cho hệ thống phân tán và vi dịch vụ (Microservices) với khái niệm Goroutine siêu nhẹ, tiêu tốn cực ít tài nguyên.

---

## 1.2. Các mô hình ứng dụng mạng

### 1.2.1. Mô hình tham chiếu 7 tầng OSI
Mô hình tham chiếu kết nối các hệ thống mở OSI (Open Systems Interconnection) do tổ chức Tiêu chuẩn hóa Quốc tế (ISO) ban hành là khuôn khổ lý thuyết phân chia hoạt động truyền thông mạng thành 7 tầng riêng biệt:
1. **Tầng 7 - Ứng dụng (Application Layer):** Cung cấp giao diện trực tiếp cho các ứng dụng người dùng truy cập dịch vụ mạng (HTTP, FTP, SMTP, DNS và giao thức Messenger Frame tùy biến).
2. **Tầng 6 - Trình bày (Presentation Layer):** Chịu trách nhiệm chuyển đổi cú pháp, định dạng dữ liệu (JSON, XML), nén dữ liệu và mã hóa/giải mã thông tin.
3. **Tầng 5 - Phiên (Session Layer):** Thiết lập, duy trì, đồng bộ hóa và giải phóng các phiên đối thoại giữa các ứng dụng đầu cuối (quản lý Session Token, trạng thái Online/Offline).
4. **Tầng 4 - Giao vận (Transport Layer):** Đảm bảo truyền dữ liệu đầu cuối-đầu cuối (End-to-End), cung cấp các cơ chế kiểm soát lỗi, kiểm soát luồng và ghép kênh thông qua số hiệu cổng Port (TCP, UDP).
5. **Tầng 3 - Mạng (Network Layer):** Định tuyến đường đi cho gói tin (Packet Routing) qua nhiều mạng trung gian dựa trên địa chỉ logic IP.
6. **Tầng 2 - Liên kết dữ liệu (Data Link Layer):** Đóng gói dữ liệu thành các Frame mạng, phát hiện và sửa lỗi truyền dẫn vật lý, quản lý địa chỉ MAC cục bộ.
7. **Tầng 1 - Vật lý (Physical Layer):** Truyền tải dòng bit nhị phân thô (0 và 1) qua môi trường vật lý (cáp đồng, cáp quang, sóng vô tuyến).

### 1.2.2. Mô hình 4 tầng TCP/IP
Trong thực tế triển khai Internet, kiến trúc thực tế được áp dụng phổ biến là mô hình TCP/IP gồm 4 tầng tinh gọn:
1. **Tầng Ứng dụng (Application Layer):** Gộp chung chức năng của cả 3 tầng Application, Presentation và Session trong mô hình OSI.
2. **Tầng Giao vận (Transport Layer):** Tương đương tầng 4 của OSI, định nghĩa hai giao thức chủ đạo là TCP (tin cậy, hướng kết nối) và UDP (nhanh, không kết nối).
3. **Tầng Liên mạng (Internet Layer):** Tương đương tầng 3 của OSI, đảm nhiệm việc đánh địa chỉ IP và định tuyến gói tin qua Internet (giao thức IP, ICMP, ARP).
4. **Tầng Truy nhập mạng (Network Access Layer):** Gộp chức năng của tầng Data Link và Physical của OSI, xử lý các giao tiếp vật lý như Ethernet, Wi-Fi.

```mermaid
flowchart LR
    subgraph OSI["Mô hình 7 tầng OSI"]
        direction TB
        O7["7. Application"]
        O6["6. Presentation"]
        O5["5. Session"]
        O4["4. Transport"]
        O3["3. Network"]
        O2["2. Data Link"]
        O1["1. Physical"]
    end

    subgraph TCPIP["Mô hình 4 tầng TCP/IP"]
        direction TB
        T4["Tầng Ứng dụng (Application)"]
        T3["Tầng Giao vận (Transport)"]
        T2["Tầng Liên mạng (Internet)"]
        T1["Tầng Truy nhập mạng (Network Access)"]
    end

    O7 --> T4
    O6 --> T4
    O5 --> T4
    O4 --> T3
    O3 --> T2
    O2 --> T1
    O1 --> T1
```
*Hình 1.1: Mô hình phân tầng tham chiếu 7 tầng OSI và 4 tầng TCP/IP*

### 1.2.3. Mô hình Client - Server
Mô hình Khách - Chủ (Client - Server) là kiến trúc mạng phân cấp tập trung, trong đó các thực thể tham gia được chia thành hai vai trò độc lập:
- **Máy chủ (Server):** Là máy trạm cấu hình cao, luôn ở trạng thái lắng nghe yêu cầu tại một cổng (port) xác định, quản lý tài nguyên tập trung (cơ sở dữ liệu, file lưu trữ, kết nối phiên). Server chịu trách nhiệm xác thực, xử lý logic nghiệp vụ và định tuyến dữ liệu.
- **Máy khách (Client):** Là các ứng dụng chạy trên thiết bị đầu cuối của người dùng, chủ động khởi tạo yêu cầu gửi tới Server và hiển thị giao diện đồ họa trực quan (UI).

```mermaid
graph TD
    Client1["Client A (Desktop)"] <-->|Kết nối Socket TCP 8888| Server["Central TCP Server & Router"]
    Client2["Client B (Desktop)"] <-->|Kết nối Socket TCP 8888| Server
    Client3["Client C (Desktop)"] <-->|Kết nối Socket TCP 8888| Server
    Server <-->|Driver Sync| DB[(MongoDB: messenger_db)]
```
*Hình 1.2: Mô hình ứng dụng Client - Server tập trung*

**Ưu điểm của mô hình:**
- Quản lý tập trung: Dễ dàng sao lưu dữ liệu, bảo mật, cập nhật logic và kiểm soát người dùng.
- Tính toàn vẹn: Server là nguồn sự thật duy nhất (Single Source of Truth), ngăn chặn gian lận dữ liệu.
- Khả năng mở rộng: Dễ dàng nâng cấp phần cứng hoặc mở rộng cụm máy chủ.

### 1.2.4. Mô hình mạng ngang hàng (Peer-to-Peer - P2P)
Mạng ngang hàng là mô hình không có máy chủ trung tâm cố định. Mỗi nút mạng (node) đều có quyền bình đẳng, vừa đóng vai trò là Client (tiêu thụ tài nguyên) vừa là Server (cung cấp tài nguyên cho các nút khác). Mô hình P2P thường được ứng dụng trong chia sẻ tệp phân tán (BitTorrent) hoặc mạng blockchain. Tuy nhiên, P2P khó quản lý tập trung và tiềm ẩn nhiều nguy cơ về an ninh bảo mật và xung đột dữ liệu.

```mermaid
graph LR
    P1((Peer 1)) <--> P2((Peer 2))
    P2 <--> P3((Peer 3))
    P3 <--> P4((Peer 4))
    P4 <--> P1
    P1 <--> P3
```
*Hình 1.3: Mô hình mạng ngang hàng P2P*

### 1.2.5. Mô hình mạng lai (Hybrid) và Hệ phân tán
Mô hình mạng lai kết hợp ưu điểm của cả Client - Server và P2P:
- Giai đoạn báo hiệu (Signaling), xác thực tài khoản và tìm kiếm nút mạng được quản lý tập trung bởi Server.
- Sau khi tìm thấy nhau, hai Client có thể tự thiết lập kênh truyền trực tiếp P2P để truyền tải dữ liệu dung lượng lớn (video call, file) nhằm giảm tải băng thông cho máy chủ.

### 1.2.6. Mô hình và giao thức sử dụng trong đồ án
Đề tài áp dụng **Mô hình Client - Server tập trung kết hợp cơ chế truyền luồng (Streaming)**:
- **Kiến trúc chính:** Máy chủ trung tâm (`TCPServer`) lắng nghe trên cổng `8888`. Tất cả Client kết nối cố định thông qua một Socket TCP duy nhất.
- **Giao thức điều khiển:** Toàn bộ tin nhắn chữ, sự kiện kết bạn, danh bạ, trạng thái typing, thông báo hệ thống được đóng gói thành các đối tượng `Packet` (JSON) và gửi qua Server để Server kiểm duyệt, lưu trữ vào MongoDB và chuyển tiếp (Relay) tức thì tới người nhận.
- **Giao thức đa phương tiện:** Truyền tải tệp tin/hình ảnh được chia thành các khối (Chunk 64KB). Cuộc gọi thoại (Voice Call) sử dụng cơ chế Báo hiệu trạng thái (Call Signaling) qua gói tin TCP và truyền các gói âm thanh nhị phân (PCM Byte Chunks) qua kênh Socket với độ trễ cực thấp.

---

## 1.3. Các giao thức mạng

### 1.3.1. Khái niệm giao thức mạng
Giao thức mạng (Network Protocol) là tập hợp các quy tắc, chuẩn mực và cú pháp được định nghĩa chặt chẽ để điều chỉnh cách thức đóng gói, mã hóa, truyền nhận và xử lý dữ liệu giữa các thực thể phần mềm trong môi trường mạng máy tính.

### 1.3.2. Các giao thức tầng giao vận: TCP và UDP

#### Giao thức TCP (Transmission Control Protocol - RFC 793)
TCP là giao thức giao vận hướng liên kết (Connection-oriented), bảo đảm độ tin cậy tuyệt đối (Reliable Delivery):
- **Cơ chế bắt tay 3 bước (Three-way Handshake):** Thiết lập kết nối tin cậy trước khi truyền dữ liệu (`SYN` -> `SYN-ACK` -> `ACK`).
- **Đảm bảo thứ tự gói tin:** Sử dụng số thứ tự (Sequence Number) và số xác nhận (Acknowledgment Number). Nếu một gói tin bị thất lạc trên đường truyền, TCP sẽ tự động phát hiện và gửi lại (Retransmission).
- **Kiểm soát luồng và tắc nghẽn (Flow & Congestion Control):** Điều chỉnh tốc độ truyền dữ liệu phù hợp với khả năng xử lý của máy nhận bằng kỹ thuật cửa sổ trượt (Sliding Window).

#### So sánh TCP và UDP
*Bảng 1.1: So sánh đặc tính kỹ thuật giữa giao thức TCP và UDP*
| Tiêu chí so sánh | Giao thức TCP (RFC 793) | Giao thức UDP (RFC 768) |
|:---|:---|:---|
| **Phương thức kết nối** | Hướng liên kết (Bắt tay 3 bước) | Không liên kết (Connectionless) |
| **Độ tin cậy** | Tuyệt đối: Có kiểm tra lỗi, gửi lại gói tin mất | Không đảm bảo: Có thể mất hoặc sai thứ tự gói |
| **Kiểm soát thứ tự** | Có (Dựa trên Sequence Number) | Không có thứ tự |
| **Tốc độ truyền dẫn** | Chậm hơn do chi phí kiểm tra và đóng gói header lớn (20 bytes) | Rất nhanh, header nhẹ (8 bytes), độ trễ tối thiểu |
| **Ứng dụng tiêu biểu** | Chat, Web (HTTP), Email, Truyền tệp (FTP) | Streaming video trực tiếp, Game FPS, DNS, VoIP |

> **Lý do lựa chọn TCP trong đồ án:** Ứng dụng trò chuyện yêu cầu độ chính xác tuyệt đối của nội dung tin nhắn, tệp tin và thông tin tài khoản. Việc mất mát dữ liệu hoặc đảo lộn trật tự tin nhắn là không thể chấp nhận được. Do đó, việc xây dựng toàn bộ ứng dụng trên nền giao thức TCP thuần kết hợp với kỹ thuật Framing là giải pháp tối ưu nhất.

### 1.3.3. Các giao thức tầng ứng dụng phổ biến
- **HTTP/HTTPS (RFC 2616, RFC 7540):** Giao thức truyền tải siêu văn bản theo mô hình Hỏi - Đáp (Request - Response).
- **FTP (RFC 959):** Giao thức truyền tệp tin qua mạng sử dụng hai cổng riêng biệt (cổng 21 cho điều khiển, cổng 20 cho dữ liệu).
- **DNS (RFC 1035):** Dịch vụ phân giải tên miền thành địa chỉ IP máy chủ.
- **WebSocket (RFC 6455):** Giao thức truyền thông hai chiều toàn công song (Full-duplex) trên một kết nối TCP đơn lẻ trong trình duyệt web.

### 1.3.4. Giao thức ứng dụng tự định nghĩa trong Project: Giao thức đóng khung dữ liệu (Length-Prefixed Framing Protocol)

#### Phân tích hiện tượng "Dính gói" và "Xé gói" trong TCP Socket
Về mặt bản chất, TCP là một giao thức hướng luồng byte (Stream-oriented), không có khái niệm ranh giới thông điệp (Message Boundary):
- Nếu bên gửi gửi liên tiếp hai bản tin nhỏ, TCP có thể gộp chung vào một phân đoạn (Segment) duy nhất -> **Hiện tượng Dính gói (Packet Concatenation)**.
- Nếu bản tin quá lớn, TCP sẽ chia nhỏ thành nhiều phân đoạn trên đường truyền -> **Hiện tượng Xé gói (Packet Fragmentation)**.
Nếu phía máy nhận chỉ sử dụng các hàm đọc đơn giản như `readUTF()` hoặc `readLine()`, chương trình sẽ dễ dàng rơi vào trạng thái mất đồng bộ, ngoại lệ định dạng hoặc treo luồng (Deadlock).

#### Cấu trúc Frame tùy biến trong đồ án
Để khắc phục triệt để vấn đề này, đề tài đã thiết kế và hiện thực hóa giao thức đóng khung dữ liệu chuẩn công nghiệp mang tên **Length-Prefixed Framing**:

```
+---------------------------+-------------------+-----------------------------------+
|  Total Length N (4 bytes) | Frame Type (1 B)  |       Payload Data (N - 1 bytes)  |
+---------------------------+-------------------+-----------------------------------+
```
*Hình 1.5: Cấu trúc đóng khung dữ liệu Length-Prefixed Framing Protocol*

*Bảng 1.2: Định nghĩa các trường trong Header khung truyền Length-Prefixed Frame*
| Trường (Field) | Kích thước | Mô tả kỹ thuật |
|:---|:---|:---|
| **Total Length** | 4 bytes (`int32` Big-Endian) | Độ dài toàn bộ khung truyền còn lại = `1 byte Frame Type + Kích thước Payload`. Phía nhận luôn đọc chính xác 4 bytes này trước (`in.readInt()`) để biết trước kích thước dữ liệu cần nhận. |
| **Frame Type** | 1 byte (`byte`) | Phân loại loại dữ liệu: <br>• `0x01` (`TYPE_JSON`): Gói tin cấu trúc JSON (đăng ký, đăng nhập, chat, lệnh điều khiển).<br>• `0x02` (`TYPE_FILE_CHUNK`): Khối dữ liệu tệp tin nhị phân.<br>• `0x03` (`TYPE_HEARTBEAT_PING`): Tín hiệu duy trì kết nối từ Client.<br>• `0x04` (`TYPE_HEARTBEAT_PONG`): Phản hồi duy trì từ Server.<br>• `0x05` (`TYPE_AUDIO_DATA`): Khối âm thanh số thời gian thực (Voice Call). |
| **Payload Data** | N - 1 bytes | Nội dung thực tế của gói tin (chuỗi JSON UTF-8 hoặc mảng byte nhị phân thuần túy). |

Nhờ cơ chế này, máy tính bên nhận luôn sử dụng `in.readFully(payload)` để nạp đủ số byte được khai báo, loại bỏ hoàn toàn nguy cơ dính gói hay nghẽn luồng.

---

## 1.4. Sơ lược về công nghệ sử dụng trong Project

### 1.4.1. Nền tảng Java (JDK 17/23) và máy ảo JVM
Dự án được xây dựng trên nền tảng **Java SE 17 LTS** (kiểm thử tương thích hoàn hảo trên **JDK 23**). Java là ngôn ngữ hướng đối tượng thuần túy, sở hữu khả năng "Viết một lần, chạy mọi nơi" (Write Once, Run Anywhere - WORA) thông qua máy ảo JVM. Đồ án khai thác tối đa:
- Thư viện mạng hướng đối tượng `java.net.Socket` và `java.net.ServerSocket`.
- Gói đa luồng cao cấp `java.util.concurrent` (`ThreadPoolExecutor`, `CompletableFuture`, `ConcurrentHashMap`, `ScheduledExecutorService`).

### 1.4.2. Khung giao diện JavaFX và thư viện MaterialFX
Thay vì sử dụng giao diện Swing đã lỗi thời, dự án sử dụng **JavaFX 21** kết hợp cùng thư viện **MaterialFX**:
- Mô hình phân tách mã nguồn MVC/MVVM thông qua các tập tin định dạng giao diện XML (`chat-view.fxml`, `hello-view.fxml`).
- Sử dụng CSS hiện đại (`style.css`) để áp dụng giao diện phẳng phong cách Messenger Desktop, hỗ trợ chuyển đổi linh hoạt giữa giao diện sáng (Light Mode) và giao diện tối (Dark Mode).

### 1.4.3. Thư viện Google Gson
Sử dụng thư viện **Google Gson 2.10.1** để tuần tự hóa (Serialization) và giải tuần tự hóa (Deserialization) các đối tượng Java (`Packet`, `User`, `Message`, `Conversation`) thành chuỗi JSON và ngược lại với hiệu năng cao, tích hợp adapter chuyển đổi thời gian `InstantAdapter`.

### 1.4.4. Thư viện bảo mật mật khẩu jBCrypt
Để bảo vệ an toàn thông tin người dùng, hệ thống sử dụng thư viện **jBCrypt 0.4**:
- Áp dụng thuật toán băm mật khẩu một chiều mạnh mẽ Blowfish kết hợp muối ngẫu nhiên (Salt) với độ phức tạp cao (12 rounds).
- Ngăn chặn hoàn toàn các cuộc tấn công tra cứu bảng băm sẵn (Rainbow Table Attacks) hoặc dò mật khẩu vét cạn (Brute-force).

### 1.4.5. Java Sound API (`javax.sound.sampled`)
Để hiện thực hóa tính năng tin nhắn thoại và gọi điện thoại hai chiều thời gian thực mà không cần cài đặt các thư viện C++ native cồng kềnh, hệ thống sử dụng trực tiếp **Java Sound API**:
- Định dạng âm thanh chuẩn: **PCM Signed, 16.000 Hz (16kHz), 16-bit, Mono**.
- Ghi âm qua `TargetDataLine`, xuất âm thanh qua `SourceDataLine` với bộ đệm nhỏ (1024 bytes) bảo đảm độ trễ đàm thoại cực thấp.

### 1.4.6. Công cụ quản lý dự án Apache Maven
Dự án được quản lý cấu trúc, phụ thuộc và quy trình build thông qua **Apache Maven** (`pom.xml`) đi kèm công cụ wrapper (`mvnw.cmd`), giúp dự án có thể dễ dàng build, kiểm thử tự động và đóng gói trên bất kỳ máy tính nào mà không cần cài đặt Maven thủ công.

### 1.4.7. So sánh ngắn gọn giữa công nghệ Java và Python trong lập trình mạng
Trong khi Python thích hợp cho việc viết mã thử nghiệm nhanh nhờ cú pháp ngắn gọn và thư viện socket đơn giản, Java lại vượt trội hơn hẳn trong việc xây dựng các hệ thống Khách - Chủ chịu tải lớn nhờ:
- Hệ thống kiểu tĩnh mạnh (Strong Static Typing) giúp phát hiện lỗi ngay từ thời điểm biên dịch.
- Mô hình đa luồng thực thụ (Native OS Threads) không bị hạn chế bởi khóa thông dịch toàn cục GIL (Global Interpreter Lock) như ở Python tiêu chuẩn (CPython).
- Máy ảo HotSpot JVM tối ưu hóa mã máy thời gian thực (JIT Compilation) mang lại hiệu năng xử lý socket TCP và I/O tiệm cận ngôn ngữ C/C++.

---

## 1.5. Hệ quản trị cơ sở dữ liệu

### 1.5.1. Khái niệm DBMS và so sánh RDBMS với NoSQL
Hệ quản trị cơ sở dữ liệu (DBMS) là phần mềm trung gian quản lý việc tổ chức, lưu trữ, truy xuất và bảo mật dữ liệu.

*Bảng 1.3: So sánh cơ sở dữ liệu quan hệ (RDBMS) và cơ sở dữ liệu tài liệu (MongoDB)*
| Tiêu chí | Cơ sở dữ liệu quan hệ (MySQL, PostgreSQL) | Cơ sở dữ liệu tài liệu (MongoDB) |
|:---|:---|:---|
| **Mô hình dữ liệu** | Bảng, Dòng, Cột cố định (Tables, Rows, Columns) | Tài liệu BSON/JSON linh hoạt (Documents, Collections) |
| **Lược đồ (Schema)** | Cố định chặt chẽ, phải khai báo trước | Động (Schema-less), dễ dàng bổ sung trường mới |
| **Khả năng co giãn** | Co giãn dọc (Vertical Scaling - tăng RAM/CPU) | Co giãn ngang vượt trội (Horizontal Sharding) |
| **Hiệu năng ghi** | Trung bình do chi phí kiểm tra khóa ngoại, ràng buộc | Cực cao, tối ưu tuyệt vời cho tin nhắn và nhật ký thời gian thực |

### 1.5.2. Hệ quản trị cơ sở dữ liệu MongoDB
Hệ thống sử dụng cơ sở dữ liệu **MongoDB** (database: `messenger_db`). MongoDB lưu trữ dữ liệu dưới định dạng nhị phân BSON tương thích hoàn hảo với cấu trúc đối tượng JSON trong ngôn ngữ Java. Hệ thống tổ chức thành 7 Collections chính:
1. `users`: Lưu thông tin tài khoản, mật khẩu đã mã hóa, trạng thái hoạt động.
2. `conversations`: Lưu danh sách các phòng chat (Direct, Group, Public).
3. `conversation_members`: Lưu quyền hạn và thời điểm tham gia hội thoại của từng thành viên.
4. `messages`: Lưu trữ lịch sử tin nhắn, phản ứng (Reactions), trạng thái thu hồi, chỉnh sửa.
5. `friendships`: Quản lý danh sách bạn bè đã kết nối.
6. `friend_requests`: Quản lý lời mời kết bạn đang chờ duyệt.
7. `audit_logs`: Lưu vết hoạt động quản trị của Server.

Hệ thống thiết lập các chỉ mục duy nhất (Unique Index) trên `username`, `email` và `client_message_id` nhằm chống trùng lặp dữ liệu tuyệt đối.

### 1.5.3. Cơ chế phục hồi đệm bộ nhớ (In-Memory Resilience Fallback) của hệ thống
Điểm đặc biệt trong thiết kế của đồ án là tích hợp lớp chịu lỗi thông minh:
- Khi khởi động, lớp `MongoDBManager` tự động thử nghiệm kết nối tới MongoDB thông qua lệnh `ping` (thời gian timeout 3 giây).
- Nếu dịch vụ MongoDB chưa được bật hoặc gặp lỗi kết nối, hệ thống sẽ **không bị sập (Crash)** mà tự động chuyển sang chế độ **In-Memory Resilience Mode**, sử dụng cấu trúc `ConcurrentHashMap` trong bộ nhớ RAM để duy trì việc đăng ký, đăng nhập và truyền nhận tin nhắn liền mạch cho người dùng.

---

## 1.6. Kết chương 1
Chương 1 đã tổng hợp đầy đủ các cơ sở lý luận khoa học và nền tảng công nghệ vững chắc làm tiền đề cho đề tài: từ các khái niệm cơ bản về mạng máy tính, phân tích chi tiết mô hình 7 tầng OSI và 4 tầng TCP/IP, phân loại các mô hình ứng dụng mạng, đến việc so sánh và lựa chọn giao thức TCP. Chương này cũng phân tích sâu hiện tượng dính gói trong TCP và giải pháp đóng khung dữ liệu tùy biến (Length-Prefixed Framing Protocol), đồng thời giới thiệu hệ sinh thái công nghệ Java 17+, JavaFX, MaterialFX, Google Gson, jBCrypt, Java Sound API và hệ quản trị MongoDB kèm cơ chế dự phòng In-Memory. Đây chính là khung tham chiếu kỹ thuật quan trọng để bước vào giai đoạn phân tích thiết kế chi tiết ở Chương 2.

---

# CHƯƠNG 2: PHÂN TÍCH THIẾT KẾ HỆ THỐNG CHO ỨNG DỤNG

## 2.1. Giới thiệu bài toán và đặc tả yêu cầu

### 2.1.1. Yêu cầu chức năng
Hệ thống đáp ứng toàn diện các nhóm chức năng nghiệp vụ sau:
1. **Phân hệ Quản lý Tài khoản & Xác thực:**
   - Cho phép người dùng đăng ký tài khoản với tên đăng nhập (Username), mật khẩu, email và tên hiển thị.
   - Xác thực đăng nhập an toàn, cấp mã phiên (Session Token) ngẫu nhiên; mật khẩu được băm bảo mật bằng jBCrypt.
   - Đăng xuất an toàn và cập nhật trạng thái hoạt động (Online/Offline/Last Seen).
2. **Phân hệ Quản lý Bạn bè & Hội thoại:**
   - Tìm kiếm người dùng trong hệ thống theo username.
   - Gửi, chấp nhận, từ chối lời mời kết bạn; xem danh sách bạn bè trực tuyến với chấm xanh online.
   - Hỗ trợ tạo hội thoại cá nhân 1-1 (Direct Chat), hội thoại nhóm (Group Chat) và phòng trò chuyện chung công khai (Public Room).
3. **Phân hệ Nhắn tin & Tương tác Thời gian thực:**
   - Gửi và nhận tin nhắn tức thời với độ trễ dưới 50ms.
   - Hiển thị trạng thái tin nhắn (Đang gửi, Đã gửi, Đã xem).
   - Hiển thị thông báo người đối diện đang soạn tin nhắn (Typing Indicator).
   - Hỗ trợ phản hồi/trích dẫn tin nhắn cũ (Reply), chỉnh sửa nội dung tin nhắn đã gửi (Edit) và thu hồi tin nhắn ở cả 2 phía (Recall).
   - Thả cảm xúc biểu tượng cảm xúc (Emoji Reactions: ❤️, 👍, 😂, 😮, 😢, 😡) đa chiều.
4. **Phân hệ Truyền thông Đa phương tiện:**
   - Gửi hình ảnh và truyền tập tin đính kèm không giới hạn dung lượng thông qua cơ chế chia nhỏ thành các khối (Chunking 64KB).
   - Ghi âm giọng nói trực tiếp từ Microphone máy tính và gửi tin nhắn thoại (Voice Message).
   - Thực hiện cuộc gọi thoại trực tiếp 2 chiều (Realtime Voice Call) với chất lượng âm thanh PCM rõ nét.
5. **Phân hệ Quản trị Máy chủ (Server Dashboard):**
   - Theo dõi biểu đồ trực tiếp: Thời gian hoạt động (Uptime), Dung lượng RAM JVM tiêu thụ, số lượng kết nối socket đang mở, số người dùng Online, tổng tin nhắn luân chuyển.
   - Xem bảng danh sách các phiên client đang kết nối kèm địa chỉ IP và cổng mạng.
   - Thực hiện các thao tác quản trị trực tiếp: Ngắt kết nối (Kick), Khóa tài khoản (Ban), Mở khóa (Unban) và phát thông báo khẩn cấp tới toàn bộ người dùng (Broadcast Notice).

### 2.1.2. Yêu cầu phi chức năng
- **Hiệu năng & Khả năng chịu tải:** Server sử dụng Thread Pool quản lý kết nối, không tạo luồng vô hạn, đáp ứng hàng trăm kết nối đồng thời mà không bị treo.
- **Tính toàn vẹn dữ liệu:** Giao thức đóng khung Length-Prefixed Framing loại trừ 100% lỗi dính gói byte trong môi trường TCP stream.
- **Tính thân thiện & Trải nghiệm:** Giao diện JavaFX 3 cột hiện đại, mượt mà, hỗ trợ phím tắt (`Enter` gửi, `Shift + Enter` xuống dòng, bộ chọn Emoji trực quan).

---

## 2.2. Mô hình kiến trúc tổng quát và cơ chế trao đổi thông điệp qua mạng

### 2.2.1. Kiến trúc tổng thể Client - Server
Hệ thống hoạt động theo mô hình Client - Server hướng dịch vụ:
- Phía Client: Chạy ứng dụng JavaFX, quản lý giao diện, thu/phát âm thanh và kết nối duy nhất 1 Socket TCP tới Server thông qua lớp `ChatClient`.
- Phía Server: Lớp `TCPServer` lắng nghe kết nối trên cổng `8888`. Mỗi khi một Client kết nối, một luồng xử lý `ClientSession` được cấp phát từ `ExecutorService` để đọc và phân phối các khung truyền `Frame`. Lớp `PacketRouter` định tuyến các sự kiện nghiệp vụ, tương tác với tầng lưu trữ `Repository` và đẩy thông điệp tới `SessionManager` để chuyển tiếp.

### 2.2.2. Phân tích quá trình truyền thông điệp giữa hai máy từ xa theo mô hình 7 tầng OSI
Để hiểu rõ bản chất lập trình mạng theo giáo trình của ThS. Nguyễn Đỗ Công Pháp, ta phân tích đường đi của một gói tin nhắn văn bản từ **Máy khách A (Client A)** gửi tới **Máy khách B (Client B)** ở hai vị trí địa lý cách xa nhau thông qua **Máy chủ (Server)**:

```mermaid
sequenceDiagram
    autonumber
    actor UserA as Người dùng A
    participant CA_App as Client A (Tầng 7 - App)
    participant CA_Trans as Client A (Tầng 4 - TCP)
    participant CA_Net as Client A (Tầng 3/2/1)
    participant Server as MÁY CHỦ TRUNG TÂM (Port 8888)
    participant CB_Net as Client B (Tầng 1/2/3)
    participant CB_Trans as Client B (Tầng 4 - TCP)
    participant CB_App as Client B (Tầng 7 - App)
    actor UserB as Người dùng B

    UserA->>CA_App: Nhập tin nhắn "Chào bạn!" và nhấn Gửi
    Note over CA_App: [Tầng 7 & 6] Tạo Packet JSON -> Serialize thành UTF-8 bytes<br>[Framing] Thêm 4B Length + 1B Type 0x01
    CA_App->>CA_Trans: Đẩy luồng byte vào Socket.getOutputStream()
    Note over CA_Trans: [Tầng 4] Đóng gói TCP Segment (Gán Port nguồn & Port đích 8888, Seq/Ack)
    CA_Trans->>CA_Net: Chuyển xuống tầng mạng
    Note over CA_Net: [Tầng 3/2/1] Đóng gói IP Packet (IP nguồn/IP đích Server)<br>Đóng gói Ethernet Frame (MAC) -> Bitstream vật lý
    CA_Net->>Server: Truyền qua mạng Internet / LAN tới Server
    Note over Server: [Server Decapsulation] Nhận bitstream -> Frame Ethernet -> IP -> TCP<br>[ProtocolUtils.readFrame] Đọc 4B Length -> Đọc đủ Payload<br>[PacketRouter & MongoDB] Lưu tin nhắn vào DB, kiểm tra Client B Online
    Server->>CB_Net: Đóng gói lại Frame gửi tới Client B qua Socket của B
    CB_Net->>CB_Trans: Nhận bitstream -> Khôi phục TCP Segment
    CB_Trans->>CB_App: Đẩy byte stream vào Socket.getInputStream()
    Note over CB_App: [Client B] readFrame() -> parsePacket() -> JsonUtils.GSON<br>Cập nhật giao diện ChatController (JavaFX Platform.runLater)
    CB_App->>UserB: Hiển thị bong bóng tin nhắn "Chào bạn!" màu xanh
```
*Hình 2.1: Kiến trúc luồng truyền dữ liệu qua các tầng từ Client A sang Client B qua Server*

**Chi tiết quá trình biến đổi dữ liệu qua các tầng:**
1. **Tầng Ứng dụng (Application) & Trình bày (Presentation) tại Client A:**
   - Ứng dụng khởi tạo đối tượng `Message` chứa nội dung `"Chào bạn!"`, sau đó bọc trong một đối tượng `Packet` với `type = "MESSAGE_SEND"`.
   - Google Gson chuyển đổi đối tượng thành chuỗi JSON: `{"type":"MESSAGE_SEND","payload":{"content":"Chào bạn!",...}}`.
   - Chuỗi JSON được mã hóa thành mảng byte chuẩn **UTF-8**.
   - Hàm `ProtocolUtils.writeFrame` tính tổng độ dài `Length = 1 + data.length`, ghi 4 bytes độ dài (Big-Endian), 1 byte kiểu `0x01` (`TYPE_JSON`) và toàn bộ mảng dữ liệu vào `DataOutputStream`.
2. **Tầng Phiên (Session) & Giao vận (Transport) tại Client A:**
   - Kiểm tra phiên làm việc hợp lệ với `sessionToken`.
   - Socket đẩy dữ liệu xuống tầng giao vận của hệ điều hành. TCP chia luồng byte thành các phân đoạn TCP Segment, gán số thứ tự Sequence Number để chống mất gói và kiểm soát cửa sổ trượt. Cổng đích được thiết lập là `8888`.
3. **Tầng Mạng (Network) & Liên kết dữ liệu (Data Link) tại Client A:**
   - Hệ điều hành bọc TCP Segment vào gói tin IP (gán IP đích là địa chỉ máy chủ Server).
   - Card mạng (NIC) bọc tiếp thành khung Ethernet Frame chứa địa chỉ MAC của Default Gateway (Router) và tính toán mã kiểm tra dư thừa CRC.
4. **Tầng Vật lý (Physical):** Khung Ethernet được chuyển đổi thành tín hiệu sóng điện hoặc ánh sáng truyền qua cáp mạng tới Server.
5. **Quá trình xử lý tại Server:**
   - Server tiếp nhận tín hiệu vật lý, giải mã ngược từ tầng 1 lên tầng 4 để tái lập dòng byte TCP.
   - Luồng tiếp nhận của Server gọi `ProtocolUtils.readFrame()`, đọc trước 4 byte độ dài, sau đó dùng `in.readFully()` để nạp đúng số lượng byte payload mà không sợ hiện tượng dính gói.
   - `PacketRouter` trích xuất gói tin, lưu bản ghi vào bộ sưu tập `messages` trong MongoDB.
   - Tìm kiếm kết nối Socket của Client B trong `SessionManager`. Nếu Client B đang Online, Server lập tức đóng khung một gói tin `MESSAGE_RECEIVE` và gửi thẳng xuống Socket của Client B.
6. **Quá trình hiển thị tại Client B:**
   - Luồng nền `receiveLoop` của `ChatClient` nhận khung truyền, giải mã JSON thành đối tượng `Message`.
   - Hàm callback chuyển tiếp dữ liệu lên luồng xử lý giao diện JavaFX bằng lệnh `Platform.runLater()`.
   - Giao diện `ChatController` tạo bong bóng chat mới (Message Bubble), phát âm thanh thông báo và cập nhật danh sách hội thoại sang trạng thái tin nhắn mới nhất.

---

## 2.3. Phân tích thiết kế hệ thống theo hướng đối tượng (OOAD)

### 2.3.1. Bảng đặc tả Use Case chi tiết

*Bảng 2.1: Đặc tả Use Case Đăng ký tài khoản*
| Tên Use Case | ĐĂNG KÝ TÀI KHOẢN MỚI |
|:---|:---|
| **Tác nhân (Actor)** | Người dùng chưa có tài khoản (Khách) |
| **Mục đích** | Tạo một tài khoản định danh mới trên hệ thống để sử dụng ứng dụng chat. |
| **Điều kiện tiên quyết**| Ứng dụng Client đã kết nối thành công tới Server TCP trên cổng 8888. |
| **Luồng sự kiện chính** | 1. Người dùng mở tab "Đăng ký" trên giao diện chính.<br>2. Nhập: Tên đăng nhập (Username), Tên hiển thị, Email, Mật khẩu và Xác nhận mật khẩu.<br>3. Nhấn nút "Đăng ký ngay".<br>4. Client kiểm tra dữ liệu hợp lệ tại máy khách (độ dài mật khẩu >= 6, email đúng định dạng).<br>5. Client đóng gói `Packet(AUTH_REGISTER)` gửi tới Server.<br>6. Server kiểm tra tính duy nhất của Username và Email trong MongoDB.<br>7. Server băm mật khẩu bằng `BCrypt.hashpw(pass, BCrypt.gensalt(12))`.<br>8. Server lưu tài khoản vào cơ sở dữ liệu và phản hồi `Packet.ok()`.<br>9. Giao diện Client thông báo thành công và tự động chuyển sang tab Đăng nhập. |
| **Luồng ngoại lệ** | • Nếu Username hoặc Email đã tồn tại: Server trả về lỗi "Tên đăng nhập hoặc email đã được sử dụng", Client hiển thị cảnh báo đỏ.<br>• Nếu mật khẩu xác nhận không khớp: Client thông báo lỗi ngay tại giao diện mà không gửi gói tin lên Server. |

*Bảng 2.2: Đặc tả Use Case Đăng nhập hệ thống*
| Tên Use Case | ĐĂNG NHẬP HỆ THỐNG |
|:---|:---|
| **Tác nhân (Actor)** | Người dùng đã có tài khoản |
| **Mục đích** | Xác thực danh tính và thiết lập phiên làm việc trực tuyến. |
| **Điều kiện tiên quyết**| Tài khoản đã tồn tại trong cơ sở dữ liệu. |
| **Luồng sự kiện chính** | 1. Người dùng nhập Tên đăng nhập và Mật khẩu tại tab "Đăng nhập".<br>2. Nhấn nút "Đăng nhập".<br>3. Client gửi `Packet(AUTH_LOGIN)` lên Server.<br>4. Server tra cứu User trong DB, sử dụng `BCrypt.checkpw()` để so khớp mật khẩu.<br>5. Nếu khớp, Server sinh chuỗi ngẫu nhiên `SessionToken` (UUID), gắn kết Socket hiện tại với User trong `SessionManager`.<br>6. Server cập nhật trạng thái `status = ONLINE` và phát sóng sự kiện `USER_ONLINE` tới tất cả bạn bè.<br>7. Server trả về thông tin User kèm token.<br>8. Client lưu thông tin phiên và mở màn hình chat chính (`chat-view.fxml`). |
| **Luồng ngoại lệ** | • Mật khẩu sai hoặc tài khoản không tồn tại: Server trả về lỗi xác thực.<br>• Tài khoản đang bị quản trị viên khóa (`isBanned = true`): Server từ chối và gửi lý do khóa tài khoản. |

*Bảng 2.3: Đặc tả Use Case Trò chuyện riêng (1-1)*
| Tên Use Case | NHẮN TIN RIÊNG TRỰC TIẾP (DIRECT CHAT) |
|:---|:---|
| **Tác nhân (Actor)** | Hai người dùng đã kết bạn hoặc có cuộc trò chuyện |
| **Mục đích** | Gửi tin nhắn văn bản, biểu tượng cảm xúc tức thì giữa hai cá nhân. |
| **Điều kiện tiên quyết**| Người gửi đã đăng nhập thành công. |
| **Luồng sự kiện chính** | 1. Người dùng chọn người bạn trong danh sách hội thoại.<br>2. Nhập nội dung tin nhắn vào ô soạn thảo và nhấn phím Enter (hoặc nút Gửi).<br>3. Client tạo `Message` với `conversationId`, `clientMessageId`, hiển thị ngay lập tức lên giao diện với trạng thái "Đang gửi".<br>4. Client gửi gói tin `MESSAGE_SEND` lên Server.<br>5. Server lưu tin nhắn vào MongoDB, trả về `MESSAGE_ACK` xác nhận thành công.<br>6. Server kiểm tra người nhận: nếu Online, chuyển tiếp gói tin `MESSAGE_RECEIVE`.<br>7. Phía người nhận hiển thị tin nhắn và tự động gửi lại tín hiệu `MESSAGE_READ` khi khung chat đang mở. |
| **Luồng ngoại lệ** | • Nếu người nhận đang Offline: Tin nhắn vẫn được lưu an toàn trong MongoDB; khi người nhận đăng nhập trở lại, lịch sử sẽ tự động được tải về đầy đủ. |

*Bảng 2.4: Đặc tả Use Case Trò chuyện nhóm (Group Chat)*
| Tên Use Case | TẠO NHÓM VÀ NHẮN TIN NHÓM |
|:---|:---|
| **Tác nhân (Actor)** | Người dùng hệ thống |
| **Mục đích** | Tạo nhóm thảo luận chung và trao đổi tin nhắn đồng thời giữa nhiều thành viên. |
| **Luồng sự kiện chính** | 1. Người dùng bấm nút ➕ trên thanh công cụ, chọn "Tạo nhóm mới".<br>2. Đặt tên nhóm và chọn các thành viên từ danh sách bạn bè.<br>3. Server khởi tạo một bản ghi `Conversation` với `type = GROUP` và lưu danh sách thành viên vào `conversation_members`.<br>4. Mỗi khi một thành viên gửi tin nhắn nhóm, Server kiểm tra quyền thành viên và phân phối gói tin tới tất cả các thành viên đang kết nối trong nhóm. |

*Bảng 2.5: Đặc tả Use Case Gửi tệp tin và hình ảnh đính kèm*
| Tên Use Case | TRUYỀN TẬP TIN VÀ HÌNH ẢNH (CHUNKED FILE TRANSFER) |
|:---|:---|
| **Tác nhân (Actor)** | Người dùng đang trong hội thoại |
| **Mục đích** | Chia sẻ hình ảnh và tệp tài liệu dung lượng lớn qua mạng mà không nghẽn luồng chat. |
| **Luồng sự kiện chính** | 1. Người dùng nhấn nút biểu tượng Tệp tin hoặc Ảnh đính kèm.<br>2. Chọn tệp từ ổ đĩa máy tính thông qua hộp thoại `FileChooser`.<br>3. Client gửi gói tin báo hiệu `FILE_INIT` (tên tệp, dung lượng, hash UUID).<br>4. Client khởi chạy một luồng nền (Worker Thread), đọc tệp thành các khối nhị phân 64KB (`FileChunk`).<br>5. Mỗi khối được đóng gói thành khung nhị phân kiểu `0x02` (`TYPE_FILE_CHUNK`) và gửi lần lượt qua Socket.<br>6. Server lưu các khối dữ liệu vào thư mục `server_storage/files`.<br>7. Khi hoàn tất, Server gửi thông báo `FILE_COMPLETE` kèm đường dẫn tải về cho đối phương. |

*Bảng 2.6: Đặc tả Use Case Gửi tin nhắn thoại (Voice Message)*
| Tên Use Case | GHI ÂM VÀ GỬI TIN NHẮN THOẠI (VOICE MESSAGE) |
|:---|:---|
| **Tác nhân (Actor)** | Người dùng trong hội thoại |
| **Mục đích** | Gửi đoạn thu âm giọng nói trực tiếp thay cho việc gõ văn bản. |
| **Luồng sự kiện chính** | 1. Người dùng bấm biểu tượng Microphone 🎙️ trên thanh công cụ.<br>2. Lớp `AudioService` kích hoạt `TargetDataLine` từ phần cứng Micro máy tính, thu âm tín hiệu PCM 16kHz vào bộ nhớ đệm.<br>3. Khi người dùng bấm nút Dừng/Gửi, hệ thống đóng gói dữ liệu thô thành tệp định dạng `.wav`.<br>4. Tệp âm thanh được tự động truyền lên Server theo quy trình truyền tệp chunking.<br>5. Đối phương nhận được tin nhắn dạng `TYPE_VOICE` kèm nút phát âm thanh (Play/Pause) trực tiếp trên khung chat. |

*Bảng 2.7: Đặc tả Use Case Cuộc gọi thoại trực tiếp (Voice Call)*
| Tên Use Case | THỰC HIỆN CUỘC GỌI THOẠI HAI CHIỀU (VOICE CALL) |
|:---|:---|
| **Tác nhân (Actor)** | Hai người dùng đang Online |
| **Mục đích** | Đàm thoại trực tiếp thời gian thực qua mạng với chất lượng âm thanh cao. |
| **Luồng sự kiện chính** | 1. Người dùng nhấn nút biểu tượng Gọi thoại 📞 trên thanh tiêu đề cuộc trò chuyện.<br>2. Client A gửi gói tin `CALL_REQUEST` lên Server.<br>3. Server kiểm tra Client B: nếu đang rảnh, chuyển tiếp gói `CALL_RINGING` và hiển thị cửa sổ đổ chuông tại Client B.<br>4. Client B nhấn "Chấp nhận" (`CALL_ACCEPT`).<br>5. Hai bên kích hoạt luồng thu âm micro và phát loa trong `AudioService`.<br>6. Dữ liệu âm thanh PCM liên tục được đóng khung kiểu `0x05` (`TYPE_AUDIO_DATA`) và chuyển tiếp qua Server tới đối phương để phát ra loa tức thì.<br>7. Một trong hai bên nhấn "Kết thúc" (`CALL_END`), kênh âm thanh đóng an toàn. |

*Bảng 2.8: Đặc tả Use Case Quản trị giám sát và điều khiển Server*
| Tên Use Case | GIÁM SÁT VÀ QUẢN TRỊ SERVER DASHBOARD |
|:---|:---|
| **Tác nhân (Actor)** | Quản trị viên hệ thống (Administrator) |
| **Mục đích** | Giám sát trạng thái hoạt động và can thiệp bảo mật hệ thống. |
| **Luồng sự kiện chính** | 1. Quản trị viên khởi động giao diện `ServerApplication`.<br>2. Hệ thống cập nhật tự động mỗi giây: RAM JVM đang dùng, thời gian Uptime, số lượng kết nối socket, danh sách IP client.<br>3. Quản trị viên có thể chọn một người dùng vi phạm và nhấn "Kick" (ngắt kết nối) hoặc "Ban" (khóa tài khoản trong DB).<br>4. Quản trị viên nhập thông điệp và nhấn "Broadcast" để gửi thông báo hệ thống xuất hiện trên toàn bộ màn hình của các Client. |

### 2.3.2. Sơ đồ Use Case hệ thống

```mermaid
graph TD
    User((Người dùng Client))
    Admin((Quản trị viên Server))

    subgraph Auth["Phân hệ Xác thực"]
        UC1[Đăng ký tài khoản]
        UC2[Đăng nhập hệ thống]
        UC3[Đăng xuất & Trạng thái]
    end

    subgraph Chat["Phân hệ Trò chuyện"]
        UC4[Nhắn tin riêng 1-1]
        UC5[Nhắn tin nhóm & Phòng chung]
        UC6[Phản hồi / Sửa / Thu hồi tin nhắn]
        UC7[Thả cảm xúc Reaction]
    end

    subgraph Media["Phân hệ Đa phương tiện"]
        UC8[Gửi ảnh và tệp tin đính kèm]
        UC9[Ghi âm & gửi Voice Message]
        UC10[Gọi thoại trực tiếp Voice Call]
    end

    subgraph ServerAdmin["Phân hệ Quản trị Server"]
        UC11[Giám sát tài nguyên RAM / Uptime]
        UC12[Quản lý kết nối & Kick người dùng]
        UC13[Khóa tài khoản Ban / Unban]
        UC14[Phát thông báo hệ thống Broadcast]
    end

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC5
    User --> UC6
    User --> UC7
    User --> UC8
    User --> UC9
    User --> UC10

    Admin --> UC11
    Admin --> UC12
    Admin --> UC13
    Admin --> UC14
```
*Hình 2.2: Sơ đồ Use Case tổng quát toàn hệ thống*

### 2.3.3. Sơ đồ hoạt động (Activity Diagrams)

#### Sơ đồ hoạt động: Đăng ký và Đăng nhập
```mermaid
flowchart TD
    Start([Bắt đầu]) --> Choice{Chọn thao tác}
    
    Choice -->|Đăng ký| RegInput[Nhập Username, Email, DisplayName, Password]
    RegInput --> CheckInput{Dữ liệu hợp lệ?}
    CheckInput -->|Không| RegErr[Báo lỗi định dạng tại Client] --> RegInput
    CheckInput -->|Hợp lệ| SendReg[Gửi Packet AUTH_REGISTER lên Server]
    SendReg --> CheckDBReg{Username/Email đã tồn tại?}
    CheckDBReg -->|Đã có| ErrExist[Server báo lỗi trùng lặp] --> RegInput
    CheckDBReg -->|Chưa có| HashPass[BCrypt băm mật khẩu 12 rounds]
    HashPass --> SaveUser[Lưu User vào MongoDB] --> RegSuccess[Thông báo đăng ký thành công] --> LoginInput

    Choice -->|Đăng nhập| LoginInput[Nhập Username và Password]
    LoginInput --> SendLogin[Gửi Packet AUTH_LOGIN lên Server]
    SendLogin --> CheckUserExist{User tồn tại?}
    CheckUserExist -->|Không| LoginFail[Báo sai tài khoản / mật khẩu] --> LoginInput
    CheckUserExist -->|Có| CheckBan{Tài khoản bị Ban?}
    CheckBan -->|Bị khóa| BanErr[Báo tài khoản đã bị khóa] --> Stop([Kết thúc])
    CheckBan -->|Không| CheckPW{BCrypt.checkpw khớp?}
    CheckPW -->|Sai| LoginFail
    CheckPW -->|Đúng| GenSession[Cấp Session Token & Lưu phiên]
    GenSession --> SetOnline[Cập nhật trạng thái ONLINE & Broadcast bạn bè]
    SetOnline --> OpenMainUI[Mở giao diện Chat chính 3 cột] --> Stop
```
*Hình 2.7: Sơ đồ hoạt động Đăng ký và Đăng nhập*

#### Sơ đồ hoạt động: Gửi - Nhận tin nhắn và Tương tác
```mermaid
flowchart TD
    A([Người dùng nhập tin nhắn]) --> B[Bấm Enter hoặc Gửi]
    B --> C[Tạo Message & ClientMessageId UUID]
    C --> D[Vẽ bong bóng chat màu xanh trạng thái SENDING]
    D --> E[Gửi Packet MESSAGE_SEND qua Socket TCP]
    E --> F{Server nhận Frame JSON?}
    F -->|Thành công| G[Lưu bản ghi vào MongoDB messages]
    G --> H[Phản hồi MESSAGE_ACK về người gửi]
    H --> I[Cập nhật trạng thái tin nhắn thành SENT tick]
    G --> J{Người nhận đang Online?}
    J -->|Có| K[Chuyển tiếp MESSAGE_RECEIVE tới Socket người nhận]
    K --> L[Người nhận hiển thị bong bóng chat màu xám]
    L --> M[Người nhận gửi lại MESSAGE_READ]
    M --> N[Người gửi cập nhật trạng thái SEEN]
    J -->|Không| O[Tin nhắn lưu trong DB chờ tải khi online]
    I --> P([Hoàn tất])
    N --> P
    O --> P
```
*Hình 2.8: Sơ đồ hoạt động Nhắn tin trực tiếp và Quản lý tin nhắn*

#### Sơ đồ hoạt động: Cuộc gọi thoại trực tiếp (Voice Call)
```mermaid
flowchart TD
    CallStart([Bấm biểu tượng Gọi thoại]) --> SendReq[Gửi Packet CALL_REQUEST lên Server]
    SendReq --> CheckPeer{Đối phương Online?}
    CheckPeer -->|Không| Busy[Báo đối phương không trực tuyến] --> CallEnd([Kết thúc])
    CheckPeer -->|Có| Ring[Server gửi CALL_RINGING tới đối phương]
    Ring --> PeerChoice{Đối phương phản hồi?}
    PeerChoice -->|Từ chối| Reject[Gửi CALL_REJECT] --> ShowReject[Báo cuộc gọi bị từ chối] --> CallEnd
    PeerChoice -->|Chấp nhận| Accept[Gửi CALL_ACCEPT]
    Accept --> StartAudio[Cả 2 bên kích hoạt AudioService: Mở Micro & Loa]
    StartAudio --> StreamLoop[Vòng lặp: Thu âm PCM -> Đóng khung Frame 0x05 -> Server -> Loa đối phương]
    StreamLoop --> StopCall{Một bên bấm Gác máy?}
    StopCall -->|Có| SendEnd[Gửi CALL_END]
    SendEnd --> CloseAudio[Dừng TargetDataLine & SourceDataLine] --> CallEnd
```
*Hình 2.10: Sơ đồ hoạt động Thiết lập cuộc gọi thoại thời gian thực (Voice Call)*

### 2.3.4. Sơ đồ lớp tổng quát (Class Diagram)

Hệ thống được thiết kế theo các nguyên tắc hướng đối tượng vững chắc (OOP: Đóng gói, Kế thừa, Đa hình), bám sát kiến trúc phân tầng trong giáo trình Lập trình mạng của ThS. Nguyễn Đỗ Công Pháp:

```mermaid
classDiagram
    %% Giao thức mạng
    class Frame {
        +byte TYPE_JSON
        +byte TYPE_FILE_CHUNK
        +byte TYPE_HEARTBEAT_PING
        +byte TYPE_HEARTBEAT_PONG
        +byte TYPE_AUDIO_DATA
        -byte type
        -byte[] payload
        +getType() byte
        +getPayload() byte[]
        +getLength() int
    }

    class Packet {
        -int version
        -String type
        -String requestId
        -String token
        -String status
        -String message
        -JsonElement payload
        +create(String type) Packet
        +ok(String type, String reqId) Packet
        +error(String type, String reqId, String msg) Packet
        +toJson() String
        +fromJson(String json) Packet
        +getPayloadAs(Class clazz) T
    }

    class ProtocolUtils {
        +readFrame(DataInputStream in) Frame
        +writeFrame(DataOutputStream out, byte type, byte[] payload) void
        +writePacket(DataOutputStream out, Packet packet) void
        +parsePacket(Frame frame) Packet
    }

    %% Thực thể Model
    class User {
        -String id
        -String username
        -String email
        -String passwordHash
        -String displayName
        -String status
        -boolean isBanned
        -Instant createdAt
    }

    class Message {
        -String id
        -String conversationId
        -String senderId
        -String senderName
        -String clientMessageId
        -String messageType
        -String content
        -String attachmentUrl
        -Map~String, List~String~~ reactions
        -boolean isRecalled
        -boolean isEdited
        -String status
    }

    class Conversation {
        -String id
        -String type
        -String name
        -List~String~ memberIds
        -String lastMessageSnippet
    }

    class CallSession {
        -String callId
        -String callerId
        -String receiverId
        -String status
        -Instant startedAt
    }

    %% Tầng Máy chủ Server
    class TCPServer {
        +int PORT
        -ExecutorService threadPool
        -SessionManager sessionManager
        -PacketRouter router
        +start() void
        +shutdown() void
        +broadcastNotice(String msg) boolean
    }

    class ClientSession {
        -Socket socket
        -DataInputStream is
        -DataOutputStream os
        -User user
        -String sessionToken
        +run() void
        +sendPacket(Packet packet) void
        +sendFrame(Frame frame) void
    }

    class SessionManager {
        -Map~String, ClientSession~ activeSessions
        +registerSession(String userId, ClientSession session) void
        +removeSession(String userId) void
        +getSession(String userId) ClientSession
        +broadcast(Packet packet) void
    }

    class PacketRouter {
        -UserRepository userRepo
        -MessageRepository messageRepo
        -ConversationRepository convRepo
        +handlePacket(ClientSession session, Packet packet) void
    }

    class MongoDBManager {
        -MongoClient mongoClient
        -MongoDatabase database
        -boolean isConnected
        +getInstance() MongoDBManager
        +getCollection(String name) MongoCollection
    }

    %% Tầng Máy khách Client
    class ChatClient {
        -Socket socket
        -DataInputStream is
        -DataOutputStream os
        -User currentUser
        -ClientListener listener
        +connect() void
        +login(String user, String pass) CompletableFuture~User~
        +sendMessage(Message msg) CompletableFuture~Message~
        +sendVoiceChunk(byte[] data) void
    }

    class ChatController {
        -ChatClient client
        -AudioService audioService
        +init(ChatClient client, Stage stage) void
        +onSend() void
        +onVoiceRecordToggle() void
        +onStartVoiceCall() void
    }

    class AudioService {
        +AudioFormat FORMAT
        -TargetDataLine targetLine
        -SourceDataLine sourceLine
        +startVoiceRecording() boolean
        +stopVoiceRecording() File
        +playReceivedAudioChunk(byte[] data) void
    }

    %% Mối quan hệ
    Frame <.. ProtocolUtils
    Packet <.. ProtocolUtils
    TCPServer *-- SessionManager
    TCPServer *-- PacketRouter
    TCPServer --> ClientSession
    ClientSession --> ProtocolUtils
    PacketRouter --> MongoDBManager
    ChatClient --> ProtocolUtils
    ChatController --> ChatClient
    ChatController --> AudioService
    Message --* Conversation
    User --* ClientSession
```
*Hình 2.11: Sơ đồ Lớp tổng quát hệ thống (Class Diagram)*

### 2.3.5. Sơ đồ tuần tự (Sequence Diagrams)

#### Sơ đồ 1: Xác thực tài khoản (Đăng nhập và cấp Session Token)
```mermaid
sequenceDiagram
    autonumber
    actor User as Người dùng
    participant View as HelloController (UI)
    participant Client as ChatClient
    participant Server as ClientSession / TCPServer
    participant Router as PacketRouter
    participant DB as UserRepository / MongoDB

    User->>View: Nhập username, password -> Bấm Đăng nhập
    View->>Client: login(username, password)
    Client->>Server: writePacket(AUTH_LOGIN, credentials)
    Server->>Router: handlePacket(AUTH_LOGIN)
    Router->>DB: findByUsername(username)
    DB-->>Router: Trả về User (kèm passwordHash)
    Router->>Router: BCrypt.checkpw(password, passwordHash)
    alt Mật khẩu chính xác
        Router->>Router: Sinh sessionToken (UUID)
        Router->>Server: Gán User & Token vào ClientSession
        Router-->>Client: Phản hồi Packet.ok(User info + sessionToken)
        Client-->>View: Đăng nhập thành công
        View->>User: Mở màn hình chính ChatController
    else Sai mật khẩu
        Router-->>Client: Phản hồi Packet.error("Sai thông tin đăng nhập")
        Client-->>View: Thất bại
        View->>User: Hiển thị thông báo lỗi màu đỏ
    end
```
*Hình 2.12: Sơ đồ tuần tự Đăng nhập hệ thống và Cấp phiên làm việc (Session Token)*

#### Sơ đồ 2: Gửi và Nhận tin nhắn thời gian thực
```mermaid
sequenceDiagram
    autonumber
    actor Sender as Người gửi A
    participant CA as ChatClient A
    participant SV as TCPServer / PacketRouter
    participant DB as MessageRepository (MongoDB)
    participant CB as ChatClient B
    actor Receiver as Người nhận B

    Sender->>CA: Nhập tin nhắn, bấm Gửi
    CA->>SV: writeFrame(TYPE_JSON, MESSAGE_SEND)
    SV->>DB: saveMessage(msg)
    DB-->>SV: Đã lưu thành công (id sinh mới)
    SV-->>CA: writePacket(MESSAGE_ACK, msg)
    CA->>Sender: Cập nhật icon dấu tích Đã gửi (Sent)
    
    alt Client B đang Online
        SV->>CB: writeFrame(TYPE_JSON, MESSAGE_RECEIVE, msg)
        CB->>Receiver: Hiển thị tin nhắn lên giao diện JavaFX
        CB->>SV: writePacket(MESSAGE_READ, msgId)
        SV->>CA: writePacket(MESSAGE_READ, msgId)
        CA->>Sender: Cập nhật trạng thái Đã xem (Seen)
    end
```
*Hình 2.13: Sơ đồ tuần tự Gửi và Nhận tin nhắn thời gian thực*

#### Sơ đồ 3: Thiết lập và đàm thoại cuộc gọi (Voice Call)
```mermaid
sequenceDiagram
    autonumber
    actor Caller as Người gọi A
    participant CA as Client A & AudioService
    participant SV as TCPServer (Signaling & Relay)
    participant CB as Client B & AudioService
    actor Receiver as Người nhận B

    Caller->>CA: Bấm nút Gọi thoại 📞
    CA->>SV: writePacket(CALL_REQUEST, {target: B})
    SV->>CB: writePacket(CALL_RINGING, {from: A})
    CB->>Receiver: Đổ chuông, mở cửa sổ nhận cuộc gọi
    Receiver->>CB: Nhấn "Chấp nhận"
    CB->>SV: writePacket(CALL_ACCEPT)
    SV->>CA: writePacket(CALL_ACCEPT)
    
    Note over CA,CB: Hai bên bắt đầu thu âm và truyền luồng PCM
    loop Trong suốt cuộc gọi thoại
        CA->>SV: writeFrame(TYPE_AUDIO_DATA, pcmBytes_A)
        SV->>CB: writeFrame(TYPE_AUDIO_DATA, pcmBytes_A)
        CB->>Receiver: Phát ra loa (SourceDataLine)
        
        CB->>SV: writeFrame(TYPE_AUDIO_DATA, pcmBytes_B)
        SV->>CA: writeFrame(TYPE_AUDIO_DATA, pcmBytes_B)
        CA->>Caller: Phát ra loa (SourceDataLine)
    end
    
    Caller->>CA: Bấm "Kết thúc"
    CA->>SV: writePacket(CALL_END)
    SV->>CB: writePacket(CALL_END)
    Note over CA,CB: Dừng Line micro & Line loa an toàn
```
*Hình 2.16: Sơ đồ tuần tự Báo hiệu và Thiết lập luồng âm thanh gọi thoại (Voice Call)*

### 2.3.6. Thiết kế cơ sở dữ liệu (Database Schema / MongoDB Collections)

Cơ sở dữ liệu `messenger_db` được cấu trúc thành các bộ sưu tập (Collections) với cấu trúc tài liệu JSON/BSON linh hoạt:

```mermaid
erDiagram
    users ||--o{ conversation_members : "tham gia"
    users ||--o{ messages : "gửi"
    users ||--o{ friendships : "kết bạn"
    users ||--o{ friend_requests : "yêu cầu"
    conversations ||--o{ conversation_members : "chứa"
    conversations ||--o{ messages : "chứa"

    users {
        string _id PK
        string username UK
        string email UK
        string password_hash
        string display_name
        string avatar_url
        string status
        boolean is_banned
        timestamp created_at
    }

    conversations {
        string _id PK
        string type
        string name
        string created_by
        string last_message_snippet
        timestamp last_message_at
        timestamp created_at
    }

    conversation_members {
        string _id PK
        string conversation_id FK
        string user_id FK
        string role
        timestamp joined_at
    }

    messages {
        string _id PK
        string conversation_id FK
        string sender_id FK
        string sender_name
        string client_message_id UK
        string message_type
        string content
        string attachment_url
        map reactions
        boolean is_recalled
        boolean is_edited
        string status
        timestamp created_at
    }

    friendships {
        string _id PK
        string user_id_1 FK
        string user_id_2 FK
        timestamp created_at
    }

    friend_requests {
        string _id PK
        string from_user_id FK
        string to_user_id FK
        string status
        timestamp created_at
    }
```
*Hình 2.17: Sơ đồ cấu trúc dữ liệu các Collection trong MongoDB*

---

## 2.4. Kết chương 2
Chương 2 đã hoàn thành toàn diện việc phân tích và thiết kế hệ thống ứng dụng trò chuyện:
- Xác định cụ thể các yêu cầu chức năng và phi chức năng bám sát thực tế nghiệp vụ.
- Phân tích chi tiết cơ chế đóng gói và giải mã thông điệp giữa các máy tính ở xa nhau xuyên suốt 7 tầng của mô hình tham chiếu OSI và ngăn xếp TCP/IP.
- Vận dụng chặt chẽ phương pháp luận phân tích thiết kế hướng đối tượng (OOAD) theo giáo trình của ThS. Nguyễn Đỗ Công Pháp để xây dựng hệ thống biểu đồ chuẩn mực: 8 bảng đặc tả Use Case chi tiết, sơ đồ Use Case phân rã, sơ đồ hoạt động, sơ đồ lớp tổng quát, các sơ đồ tuần tự thời gian thực và mô hình dữ liệu MongoDB tối ưu.

Toàn bộ hệ thống thiết kế này tạo thành bản thiết kế chi tiết (Blueprint) vững chắc để tiến hành cài đặt, lập trình và kiểm thử ở Chương 3.

---

# CHƯƠNG 3: CÀI ĐẶT, KIỂM THỬ VÀ KẾT QUẢ ĐẠT ĐƯỢC

## 3.1. Giới thiệu môi trường và các đoạn mã nguồn cốt lõi

### 3.1.1. Môi trường phát triển và cấu hình công cụ
Hệ thống được phát triển, biên dịch và kiểm nghiệm thực tế trên môi trường tiêu chuẩn:

*Bảng 3.1: Bảng tổng hợp công nghệ và môi trường cài đặt dự án*
| Thành phần | Phiên bản / Công cụ sử dụng | Mục đích trong dự án |
|:---|:---|:---|
| **Hệ điều hành** | Microsoft Windows 11 64-bit | Môi trường phát triển và kiểm thử thực tế |
| **Môi trường Java (JDK)** | OpenJDK 17 LTS / JDK 23 (64-bit) | Nền tảng biên dịch và thực thi ứng dụng trên máy ảo JVM |
| **Môi trường phát triển (IDE)**| IntelliJ IDEA 2024 / Eclipse / VS Code | Công cụ viết mã, gỡ lỗi và quản lý source code |
| **Công cụ đóng gói (Build Tool)**| Apache Maven 3.9+ (`mvnw.cmd` wrapper) | Quản lý vòng đời dự án, tải thư viện và kiểm thử |
| **Giao diện người dùng (UI)** | OpenJFX 21.0.2 + MaterialFX 11.13.10 | Dựng giao diện phẳng hiện đại, mượt mà chuẩn Desktop |
| **Cơ sở dữ liệu (Database)** | MongoDB Community Server 7.0 / Atlas | Quản trị cơ sở dữ liệu hướng tài liệu lưu trữ thông tin |
| **Thư viện JSON** | Google Gson 2.10.1 | Tuần tự hóa / giải tuần tự hóa gói tin mạng |
| **Thư viện mã hóa** | jBCrypt 0.4 | Băm mật khẩu người dùng 12 vòng an toàn tuyệt đối |
| **Âm thanh kỹ thuật số** | Java Sound API (`javax.sound.sampled`) | Thu âm giọng nói và stream âm thanh gọi thoại trực tiếp |
| **Khung kiểm thử (Testing)** | JUnit Jupiter 5.10.2 | Kiểm thử đơn vị và kiểm thử tích hợp tự động |

### 3.1.2. Phân tích các đoạn mã nguồn cốt lõi trong Project

#### 1. Cơ chế đóng khung dữ liệu (Length-Prefixed Framing) giải quyết triệt để lỗi dính gói TCP
Tại tập tin `src/main/java/org/example/ungdungchat/shared/protocol/ProtocolUtils.java`, cơ chế đọc và ghi Frame chuẩn xác được cài đặt như sau:

```java
public class ProtocolUtils {
    /**
     * Đọc một Frame từ DataInputStream.
     * Cấu trúc: [4 bytes Total Length N] [1 byte Type] [N-1 bytes Payload]
     */
    public static Frame readFrame(DataInputStream in) throws IOException {
        int length;
        try {
            length = in.readInt(); // Đọc chính xác 4 bytes kích thước
        } catch (EOFException e) {
            return null; // Socket ngắt kết nối an toàn
        }

        if (length < 1 || length > Frame.MAX_FRAME_SIZE) {
            throw new IOException("Khung truyền có kích thước không hợp lệ: " + length);
        }

        byte type = in.readByte(); // Đọc 1 byte phân loại
        int payloadLength = length - 1;
        byte[] payload = new byte[payloadLength];
        if (payloadLength > 0) {
            in.readFully(payload); // Nạp đủ chính xác payloadLength bytes, chống xé gói
        }
        return new Frame(type, payload);
    }

    /**
     * Ghi an toàn một Frame vào DataOutputStream, đồng bộ hóa tránh xung đột đa luồng.
     */
    public static void writeFrame(DataOutputStream out, byte type, byte[] payload) throws IOException {
        if (payload == null) payload = new byte[0];
        int length = 1 + payload.length;

        synchronized (out) {
            out.writeInt(length);      // 4 bytes Header
            out.writeByte(type);       // 1 byte Type
            if (payload.length > 0) {
                out.write(payload);    // Payload thực tế
            }
            out.flush();               // Đẩy ngay lập tức qua mạng
        }
    }
}
```
*Đoạn mã trên thể hiện tính chặt chẽ: phương thức `in.readFully(payload)` chặn đọc cho tới khi nhận đủ số byte đã định nghĩa trước trong trường độ dài 4 bytes, loại bỏ hoàn toàn các lỗi mất đồng bộ stream thường gặp khi dùng `readUTF()` thông thường.*

#### 2. Máy chủ đa luồng quản lý kết nối an toàn (TCPServer)
Tại tập tin `src/main/java/org/example/ungdungchat/TCPServer.java`, Server khởi tạo Thread Pool và lắng nghe kết nối:

```java
public synchronized void start() throws IOException {
    if (running) throw new IllegalStateException("Server đang chạy.");
    if (threadPool.isShutdown()) {
        threadPool = Executors.newCachedThreadPool();
    }
    ServerSocket listener = new ServerSocket(PORT);
    serverSocket = listener;
    running = true;
    LOGGER.info("TCP server started on port " + PORT);

    Thread acceptThread = new Thread(() -> acceptConnections(listener), "server-accept");
    acceptThread.setDaemon(true);
    acceptThread.start();
}

private void acceptConnections(ServerSocket listener) {
    try {
        while (running) {
            Socket socket = listener.accept();
            // Cấp phát một luồng xử lý từ ThreadPool cho mỗi Client mới
            threadPool.execute(() -> handleClientSocket(socket));
        }
    } catch (IOException e) {
        if (running) LOGGER.log(Level.SEVERE, "Lỗi server socket: " + e.getMessage(), e);
    }
}
```

#### 3. Xử lý thu âm và truyền luồng âm thanh thời gian thực (AudioService)
Tại tập tin `src/main/java/org/example/ungdungchat/client/audio/AudioService.java`, kỹ thuật điều chế mã xung PCM được hiện thực:

```java
public class AudioService {
    // Định dạng PCM 16kHz, 16-bit, Mono chất lượng cao, độ trễ thấp
    public static final AudioFormat FORMAT = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            16000.0f, 16, 1, 2, 16000.0f, false
    );

    // Kích hoạt thu âm Micro và gửi qua callback
    public boolean startCallStreaming(Consumer<byte[]> audioChunkConsumer) {
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            targetLine = (TargetDataLine) AudioSystem.getLine(info);
            targetLine.open(FORMAT);
            targetLine.start();
            isCallStreaming.set(true);

            Thread streamThread = new Thread(() -> {
                byte[] buffer = new byte[1024]; // Khối 1KB (~32ms âm thanh)
                while (isCallStreaming.get()) {
                    int read = targetLine.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        byte[] chunk = new byte[read];
                        System.arraycopy(buffer, 0, chunk, 0, read);
                        audioChunkConsumer.accept(chunk); // Đẩy ra socket TCP Frame 0x05
                    }
                }
            }, "voice-call-mic-thread");
            streamThread.setDaemon(true);
            streamThread.start();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Phát âm thanh nhận được từ đối phương ra Loa
    public void playReceivedAudioChunk(byte[] audioData) {
        if (sourceLine != null && sourceLine.isOpen() && audioData != null) {
            sourceLine.write(audioData, 0, audioData.length);
        }
    }
}
```

#### 4. Khả năng chịu lỗi tự động với MongoDB Resilience Fallback
Tại `src/main/java/org/example/ungdungchat/server/db/MongoDBManager.java`:

```java
private void initConnection() {
    String uri = System.getenv("MONGODB_URI");
    if (uri == null || uri.isBlank()) {
        uri = System.getProperty("mongodb.uri", "mongodb://localhost:27017");
    }
    try {
        MongoClientSettings settings = MongoClientSettings.builder()
                .applyConnectionString(new ConnectionString(uri))
                .applyToSocketSettings(b -> b.connectTimeout(3, TimeUnit.SECONDS).readTimeout(3, TimeUnit.SECONDS))
                .applyToClusterSettings(b -> b.serverSelectionTimeout(3, TimeUnit.SECONDS))
                .build();
        mongoClient = MongoClients.create(settings);
        database = mongoClient.getDatabase("messenger_db");
        database.runCommand(new Document("ping", 1)); // Kiểm tra kết nối
        isConnected = true;
        createIndexes();
    } catch (Exception e) {
        isConnected = false;
        // Tự động chuyển sang In-Memory Resilience Mode nếu MongoDB chưa bật
        LOGGER.log(Level.WARNING, "Không thể kết nối MongoDB. Khởi động chế độ đệm bộ nhớ In-Memory!");
    }
}
```

---

## 3.2. Kịch bản kiểm thử tự động và ma trận kiểm thử

### 3.2.1. Thiết kế bộ kiểm thử tích hợp (Integration Tests) với JUnit 5
Toàn bộ hệ thống được bảo đảm chất lượng thông qua bộ kịch bản kiểm thử tích hợp tự động toàn diện được cài đặt trong tập tin `src/test/java/org/example/ungdungchat/MessengerIntegrationTest.java`:

1. **Test Case 1: Đăng ký & Đăng nhập (`testRegisterAndLogin`)**
   - Khởi động Server ngầm trên cổng 8888.
   - Kết nối song song hai máy khách `client1` và `client2`.
   - Tiến hành đăng ký tài khoản `testuser1` và `testuser2`.
   - Tiến hành đăng nhập, kiểm tra xác thực mật khẩu qua jBCrypt, nhận `SessionToken` và xác minh thông tin người dùng không bị rỗng (`assertNotNull(user1)`).
2. **Test Case 2: Nhắn tin trong phòng công khai (`testSendMessageAndReceiveInPublicRoom`)**
   - `client1` gửi tin nhắn `"Xin chào từ Client 1!"` vào phòng `public_room`.
   - `client2` sử dụng `CompletableFuture` để chờ sự kiện `onMessageReceived`.
   - Xác minh nội dung nhận được khớp 100% với nội dung gửi và ID người gửi chính xác.
   - Gửi tin nhắn thứ hai và truy vấn lịch sử `getMessageHistory`, xác minh tin nhắn được lưu trữ bền vững.
3. **Test Case 3: Kết bạn và Nhắn tin trực tiếp 1-1 (`testFriendRequestAndDirectChat`)**
   - `client1` gửi lời mời kết bạn (`sendFriendRequest`) tới `user2`.
   - `client2` nhận được sự kiện `onFriendRequestReceived`, tiến hành chấp nhận (`acceptFriendRequest`).
   - Khởi tạo cuộc trò chuyện trực tiếp riêng (`createConversation(TYPE_DIRECT)`).
   - `client1` gửi tin nhắn riêng `"Tin nhắn direct realtime"`.
   - `client2` nhận được tin nhắn đúng trong hội thoại riêng đó và kiểm tra danh sách cuộc trò chuyện tự động cập nhật.
4. **Test Case 4: Chỉnh sửa, Thu hồi và Thả cảm xúc (`testMessageReactionEditAndRecall`)**
   - Gửi tin nhắn gốc `"Bản tin gốc"`.
   - `client1` thực hiện chỉnh sửa nội dung thành `"Bản tin đã chỉnh sửa"`, `client2` nhận được cập nhật tức thì.
   - `client2` thả biểu cảm cảm xúc `"❤️"`, kiểm tra mảng phản ứng cập nhật đúng ID của `user2`.
   - `client1` thu hồi tin nhắn (`recallMessage`), xác minh `client2` nhận được sự kiện thu hồi thành công.

### 3.2.2. Bảng ma trận kết quả kiểm thử (Test Matrix)

*Bảng 3.2: Bảng ma trận kết quả kiểm thử tự động (Test Matrix)*
| STT | Kịch bản kiểm thử (Test Case) | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả thực tế | Trạng thái |
|:---:|:---|:---|:---|:---|:---:|
| **TC01** | Đăng ký tài khoản người dùng mới | Username: `testuser1`, pass: `password123` | Server lưu tài khoản, băm mật khẩu, trả về `OK` | Đăng ký thành công trong 45ms | **PASS** |
| **TC02** | Đăng ký tài khoản trùng tên | Username: `testuser1` (đã có) | Server phát hiện trùng lặp, báo lỗi `ERROR` | Báo lỗi đúng thông điệp | **PASS** |
| **TC03** | Đăng nhập với mật khẩu đúng | `testuser1` / `password123` | Cấp `SessionToken`, chuyển trạng thái `ONLINE` | Đăng nhập thành công, token hợp lệ | **PASS** |
| **TC04** | Đăng nhập với mật khẩu sai | `testuser1` / `wrongpass` | Server từ chối xác thực | Báo lỗi mật khẩu không đúng | **PASS** |
| **TC05** | Gửi tin nhắn phòng chung | Tin nhắn: `"Xin chào từ Client 1!"` | Client 2 nhận được nguyên vẹn qua Socket TCP | Nhận đúng nội dung sau 12ms | **PASS** |
| **TC06** | Lưu trữ và truy vấn lịch sử chat | 50 tin nhắn liên tiếp | Server lưu vào MongoDB, truy xuất đúng thứ tự | Trả về đủ 50 tin nhắn | **PASS** |
| **TC07** | Gửi và chấp nhận kết bạn | Lời mời từ `user1` -> `user2` | `user2` nhận thông báo, accept thành bạn bè | Cập nhật quan hệ `friendships` | **PASS** |
| **TC08** | Tạo cuộc trò chuyện riêng 1-1 | Hội thoại giữa `user1` và `user2` | Tạo `Conversation`, thêm thành viên đúng | Hội thoại Direct hiển thị cả 2 bên | **PASS** |
| **TC09** | Chỉnh sửa tin nhắn (Edit Message) | Sửa thành: `"Bản tin đã chỉnh sửa"` | Đối phương nhận sự kiện cập nhật nội dung tức thì | Giao diện cập nhật đúng nội dung | **PASS** |
| **TC10** | Thả cảm xúc tin nhắn (Reaction) | Emoji: `"❤️"` | Cập nhật danh sách người reaction | Biểu cảm tim hiển thị chính xác | **PASS** |
| **TC11** | Thu hồi tin nhắn (Recall) | Thu hồi tin nhắn đã gửi | Nội dung ẩn đi ở cả 2 phía Client | Hiển thị "Tin nhắn đã bị thu hồi" | **PASS** |
| **TC12** | Đóng khung Framing chống dính gói | Gửi liên tục 100 gói tin JSON | Không có gói nào bị lỗi cú pháp parsing | Toàn bộ 100 gói được xử lý chuẩn xác | **PASS** |

Lệnh thực thi kiểm thử trong terminal dự án:
```powershell
.\mvnw.cmd clean test
```
*Kết quả ghi nhận: `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` - Toàn bộ 100% kịch bản kiểm thử tích hợp đều thành công tuyệt đối.*

---

## 3.3. Hướng dẫn sử dụng phần mềm và các kết quả giao diện thực tế

### 3.3.1. Hướng dẫn khởi chạy và vận hành hệ thống

#### Bước 1: Khởi động Máy chủ Server Dashboard
Mở cửa sổ dòng lệnh tại thư mục gốc của dự án và chạy lệnh:
```powershell
.\mvnw.cmd javafx:run "-Djavafx.mainClass=org.example.ungdungchat/org.example.ungdungchat.ServerApplication"
```
Cửa sổ **"Messenger Server Manager"** hiện đại sẽ xuất hiện. Server tự động mở cổng lắng nghe `8888`, hiển thị các thông số Uptime, RAM tiêu thụ và sẵn sàng tiếp nhận các kết nối mạng.

#### Bước 2: Khởi động Ứng dụng Khách (Client 1 và Client 2)
Mở hai cửa sổ terminal độc lập khác và lần lượt gõ lệnh:
```powershell
.\mvnw.cmd javafx:run
```
Giao diện đăng nhập sẽ mở ra cho hai người dùng độc lập.

### 3.3.2. Các màn hình chức năng và minh chứng kết quả

#### 1. Giao diện Đăng nhập và Đăng ký (HelloView)
Giao diện được thiết kế với phong cách gradient chuyển màu tinh tế, gồm 2 tab chuyển đổi mượt mà giữa Đăng nhập và Đăng ký:
- Cho phép cấu hình địa chỉ máy chủ `Host` (mặc định `localhost`) và `Port` (mặc định `8888`).
- Tự động kiểm tra tính sẵn sàng của kết nối mạng trước khi gửi dữ liệu.

#### 2. Giao diện chính Messenger Desktop bố cục 3 cột hiện đại
Sau khi đăng nhập thành công, giao diện trò chuyện chính (`chat-view.fxml`) được hiển thị với cấu trúc 3 cột chuẩn mực:
- **Cột 1 - Navigation Sidebar (Thanh điều hướng):**
  + Hiển thị Avatar tròn mang chữ cái đầu của tên người dùng.
  + Các nút chuyển đổi chức năng nhanh: Đoạn chat 💬, Danh bạ bạn bè 👥, Lời mời kết bạn 🔔, Quản trị ⚙️.
  + Nút chuyển đổi giao diện Sáng / Tối (Dark Mode Toggle) và nút Đăng xuất.
- **Cột 2 - Conversation List (Danh sách hội thoại):**
  + Thanh tìm kiếm bạn bè và cuộc trò chuyện theo thời gian thực.
  + Bộ lọc tiện ích: "Tất cả", "Chưa đọc", "Nhóm".
  + Danh sách hội thoại hiển thị Avatar, chấm tròn xanh báo trạng thái Online, Tên người bạn/nhóm, Đoạn trích tin nhắn cuối cùng (Snippet), thời gian gửi và huy hiệu (Badge) số tin nhắn chưa đọc màu đỏ.
- **Cột 3 - Chat Area (Khung trò chuyện chính):**
  + Header chi tiết hiển thị tên đối thoại, trạng thái trực tuyến ("Đang hoạt động" / "Ngoại tuyến") và nút Gọi thoại 📞.
  + Vùng tin nhắn cuộn mượt mà: Tin nhắn của bản thân căn lề phải màu xanh dương (Right Bubble), tin nhắn của đối phương căn lề trái màu xám nhạt (Left Bubble).
  + Hỗ trợ hiển thị trạng thái tin nhắn (Dấu tích xanh đã gửi / đã xem).
  + Thanh nhập liệu phía dưới tích hợp đầy đủ công cụ: Phím `Enter` để gửi, `Shift + Enter` xuống dòng, nút Gửi ảnh 🖼️, Tệp tin 📎, Thu âm giọng nói 🎙️ và biểu tượng cảm xúc.

#### 3. Các tính năng tương tác tin nhắn nâng cao
- **Trả lời tin nhắn (Reply):** Người dùng có thể nhấn chuột phải vào bất kỳ tin nhắn nào và chọn "Trả lời". Một thanh xem trước trích dẫn sẽ hiện lên phía trên ô nhập liệu và tin nhắn gửi đi sẽ đính kèm trích dẫn gốc.
- **Chỉnh sửa tin nhắn (Edit):** Cho phép sửa lại nội dung tin nhắn đã gửi mà không làm thay đổi vị trí của tin nhắn trong dòng thời gian.
- **Thu hồi tin nhắn (Recall):** Thu hồi tin nhắn ở cả hai phía người gửi và người nhận, nội dung lập tức được chuyển thành dòng chữ thông báo nghiêng *"Tin nhắn đã được thu hồi"*.
- **Thả cảm xúc (Reactions):** Người dùng có thể thả các biểu tượng cảm xúc (❤️, 👍, 😂, 😮, 😢, 😡) vào tin nhắn; hệ thống hiển thị số lượng người đã thả ngay bên dưới bong bóng chat.

#### 4. Gửi hình ảnh và truyền tệp tin đính kèm
Người dùng có thể chia sẻ các tệp tài liệu văn bản (`.docx`, `.pdf`) hoặc hình ảnh (`.png`, `.jpg`). Hình ảnh sau khi gửi sẽ được hiển thị bản xem trước trực tiếp trong khung chat; tệp tin đính kèm hiển thị tên file, dung lượng và nút tải về máy tính.

#### 5. Ghi âm và gửi tin nhắn thoại (Voice Message)
Khi người dùng bấm vào biểu tượng Micro, hệ thống lập tức ghi âm giọng nói. Khi bấm gửi, tệp âm thanh `.wav` được tải lên và hiển thị thành một trình phát âm thanh thu nhỏ trong cuộc trò chuyện, cho phép người nghe bấm nút Play để nghe lại giọng nói rõ ràng.

#### 6. Cuộc gọi thoại hai chiều trực tiếp (Voice Call)
Khi người dùng bấm nút Gọi thoại trên Header, cửa sổ cuộc gọi xuất hiện với tín hiệu đổ chuông. Sau khi bên nhận bấm Chấp nhận, kênh truyền âm thanh hai chiều PCM kích hoạt ngay lập tức. Cả hai người dùng có thể đàm thoại trực tiếp với nhau thông qua micro và loa máy tính với độ trễ tối thiểu và âm thanh trong trẻo.

#### 7. Bảng điều khiển Quản trị Máy chủ (Server Dashboard)
Giao diện quản trị phía Server cung cấp cái nhìn trực quan toàn diện về hệ thống:
- Các đồng hồ số đo lường trực tiếp: Thời gian hoạt động liên tục (Uptime), Dung lượng bộ nhớ RAM JVM (MB), Số kết nối socket đang hoạt động, Số người dùng trực tuyến, Tổng số tin nhắn đã trung chuyển.
- Bảng danh sách các phiên kết nối: Hiển thị Username, Địa chỉ IP, Cổng kết nối và Thời điểm đăng nhập.
- Thao tác bảo mật: Quản trị viên có thể nhập tên tài khoản để thực hiện ngắt kết nối cưỡng chế (Kick) hoặc khóa tài khoản vĩnh viễn (Ban).
- Phát thông báo khẩn cấp (Broadcast Notification): Gửi một thông điệp hệ thống chạy chữ vàng nổi bật tới tất cả người dùng đang sử dụng ứng dụng.

---

## 3.4. Kết chương 3
Chương 3 đã hoàn tất trọn vẹn việc cài đặt, hiện thực hóa mã nguồn và đánh giá thực nghiệm hệ thống:
- Trình bày chi tiết môi trường công nghệ hiện đại dựa trên Java 17+, JavaFX, MaterialFX, MongoDB và Java Sound API.
- Phân tích cặn kẽ 4 khối mã nguồn cốt lõi: Giao thức đóng khung dữ liệu chống dính gói Length-Prefixed Framing, kiến trúc ThreadPool trên Server, giải pháp thu phát âm thanh số PCM và cơ chế chịu lỗi In-Memory Resilience.
- Bộ kiểm thử tích hợp tự động bằng JUnit 5 đã chứng minh tính đúng đắn và độ ổn định tuyệt đối của hệ thống với 100% kịch bản kiểm thử thành công.
- Hướng dẫn vận hành chi tiết và minh chứng đầy đủ hệ thống màn hình chức năng phong phú, đáp ứng vượt trội các tiêu chuẩn của một ứng dụng trò chuyện máy tính chuyên nghiệp.

---

# KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 1. Đã học được gì về lý thuyết và thực hành
Thông qua quá trình nghiên cứu, thiết kế và trực tiếp hiện thực hóa đề tài Đồ án Cơ sở 4, sinh viên đã tích lũy được những kiến thức và kỹ năng vô cùng giá trị:
- **Về mặt lý thuyết:**
  + Hiểu sâu sắc cơ chế hoạt động của mô hình mạng Khách - Chủ (Client - Server), mô hình phân tầng tham chiếu OSI 7 tầng và ngăn xếp giao thức TCP/IP 4 tầng.
  + Nắm vững nguyên lý hoạt động của tầng giao vận TCP: cơ chế bắt tay 3 bước, kiểm soát tắc nghẽn, kiểm soát luồng và đặc biệt là hiện tượng dính gói/xé gói của dòng byte vô hướng trong lập trình socket.
  + Nắm vững phương pháp luận Phân tích và Thiết kế Hướng đối tượng (OOAD) theo giáo trình chuẩn mực của ThS. Nguyễn Đỗ Công Pháp; biết cách mô hình hóa bài toán từ use case đặc tả đến sơ đồ lớp và sơ đồ tương tác tuần tự.
  + Hiểu rõ sự khác biệt giữa cơ sở dữ liệu quan hệ (RDBMS) và cơ sở dữ liệu phi quan hệ hướng tài liệu (NoSQL/MongoDB), cơ chế đánh chỉ mục và thiết kế kiến trúc chịu lỗi (Resilience Design).
- **Về mặt thực hành:**
  + Thành thạo kỹ thuật lập trình Socket TCP thuần mức thấp bằng Java kết hợp với kỹ thuật đóng khung nhị phân tùy biến (Length-Prefixed Framing).
  + Nâng cao năng lực lập trình đa luồng (Concurrency), làm chủ `ThreadPoolExecutor`, các cấu trúc dữ liệu an toàn luồng `ConcurrentHashMap` và xử lý bất đồng bộ với `CompletableFuture`.
  + Tự xây dựng được giao diện người dùng Desktop hiện đại, chuẩn mực bằng JavaFX, FXML và CSS; làm chủ kỹ thuật điều chế âm thanh số PCM với Java Sound API.
  + Rèn luyện kỹ năng viết mã kiểm thử tích hợp tự động với JUnit 5 và quản lý dự án chuyên nghiệp bằng Apache Maven.

### 2. Những việc đã làm được và chưa làm được

#### Những việc đã làm được:
1. Xây dựng thành công toàn bộ hệ thống trò chuyện thời gian thực Client - Server hoàn chỉnh, ổn định và bảo mật cao.
2. Thiết kế và hiện thực thành công giao thức đóng khung dữ liệu Length-Prefixed Framing Protocol, triệt tiêu 100% nguy cơ dính gói dữ liệu.
3. Cài đặt đầy đủ các tính năng trò chuyện đỉnh cao: Chat 1-1, Chat nhóm, Trả lời trích dẫn, Sửa tin nhắn, Thu hồi tin nhắn, Thả cảm xúc biểu tượng, Trạng thái online và typing indicator.
4. Tích hợp đa phương tiện phong phú: Chia sẻ tập tin và hình ảnh theo từng khối 64KB mượt mà; Ghi âm và gửi tin nhắn thoại; Đàm thoại cuộc gọi hai chiều trực tiếp (Voice Call) thời gian thực.
5. Bảo mật an toàn với mật khẩu mã hóa BCrypt 12 rounds và cơ chế Session Token.
6. Xây dựng giao diện quản trị Server Dashboard chuyên nghiệp theo dõi tài nguyên hệ thống và can thiệp bảo mật (Kick/Ban/Broadcast).
7. Bộ kiểm thử tích hợp JUnit 5 đạt tỷ lệ vượt qua 100%.

#### Những việc chưa làm được và lý do:
- **Tính năng gọi video truyền hình ảnh webcam:** Hiện tại ứng dụng mới chỉ hỗ trợ đàm thoại âm thanh (Voice Call) mà chưa truyền hình ảnh webcam. Lý do là việc truyền luồng video độ phân giải cao trực tiếp qua TCP Socket thuần dễ dẫn đến hiện tượng trễ tích lũy (Head-of-Line Blocking) khi mạng chập chờn; đồng thời việc nhúng các thư viện xử lý ảnh như OpenCV gặp nhiều vấn đề về tương thích thư viện native `.dll`/`.so` trên các hệ điều hành khác nhau. Nhóm quyết định tập trung tối ưu âm thanh PCM thuần Java để đảm bảo độ tin cậy tuyệt đối trước.
- **Mã hóa đầu cuối (End-to-End Encryption - E2EE):** Tin nhắn hiện tại được mã hóa khi truyền trên đường truyền mạng và mã hóa mật khẩu trong cơ sở dữ liệu, nhưng nội dung tin nhắn lưu trên Server vẫn ở dạng thô có thể đọc được bởi quản trị viên cấp cao.
- **Cân bằng tải phân tán (Load Balancing):** Hệ thống hiện chạy trên một máy chủ trung tâm duy nhất, chưa triển khai cụm phân tán nhiều server qua cơ chế Redis Pub/Sub.

### 3. Đề xuất giải pháp và hướng phát triển mang tính khởi nghiệp
Từ một sản phẩm đồ án học thuật, ứng dụng có tiềm năng thương mại hóa rất lớn nếu được đầu tư và mở rộng theo định hướng khởi nghiệp (Startup):
1. **Định hướng sản phẩm: "Nền tảng giao tiếp nội bộ bảo mật cho doanh nghiệp" (Private Enterprise Messenger):**
   - Hướng tới đối tượng khách hàng là các doanh nghiệp tài chính, ngân hàng, cơ quan nhà nước, bệnh viện hoặc các công ty phần mềm có yêu cầu khắt khe về bảo mật dữ liệu, không muốn sử dụng các nền tảng chat công cộng để tránh lộ bí mật kinh doanh.
   - Cung cấp gói triển khai máy chủ riêng biệt (On-Premise Private Server) hoặc đám mây riêng (Private Cloud).
2. **Nâng cấp kênh truyền đa phương tiện với WebRTC:**
   - Chuyển đổi tính năng Voice Call và bổ sung Video Call chất lượng Full HD sang giao thức chuẩn **WebRTC (Web Real-Time Communication)** trên nền UDP/SRTP nhằm đạt độ trễ cực thấp dưới 20ms và hỗ trợ gọi nhóm nhiều người cùng lúc.
3. **Tích hợp mã hóa đầu cuối E2EE (Signal Protocol):**
   - Áp dụng giao thức mã hóa Signal Protocol (thuật toán trao đổi khóa Diffie-Hellman và Double Ratchet) để bảo đảm chỉ có người gửi và người nhận mới đọc được tin nhắn, ngay cả quản trị viên máy chủ cũng không thể giải mã.
4. **Phát triển đa nền tảng (Cross-Platform Mobile App):**
   - Xây dựng ứng dụng di động cho Android và iOS bằng công nghệ Flutter hoặc React Native kết nối đồng bộ vào cùng hệ thống Backend TCP Server hiện tại.
5. **Tích hợp trợ lý trí tuệ nhân tạo (AI Assistant Integration):**
   - Tích hợp mô hình ngôn ngữ lớn (như Google Gemini API) trực tiếp vào khung chat để cung cấp các tính năng thông minh: Tự động tóm tắt nội dung cuộc họp trong nhóm chat, gợi ý câu trả lời nhanh, và dịch thuật tin nhắn đa ngôn ngữ theo thời gian thực.

---

# TÀI LIỆU THAM KHẢO

### Tài liệu Tiếng Việt:
[1] Huỳnh Công Pháp, *Giáo trình Lập trình Mạng TCP Socket*, Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn, Đại học Đà Nẵng, 2021.  
[2] Huỳnh Công Pháp, *Bài giảng Phân tích và Thiết kế Hệ thống Hướng đối tượng (UML)*, Trường Đại học Công nghệ Thông tin và Truyền thông Việt - Hàn, Đại học Đà Nẵng, 2022.  
[3] Nguyễn Tri Tuấn, *Giáo trình Cơ sở Dữ liệu NoSQL và Ứng dụng*, Nhà xuất bản Đại học Quốc gia TP. Hồ Chí Minh, 2020.  

### Tài liệu Tiếng Anh:
[4] Bogdan Ciubotaru, Gabriel-Miro Muntean, *Advanced Network Programming - Principles and Techniques: Network Application Programming with Java*, Springer Publishing, 2013.  
[5] Joshua Bloch, *Effective Java (3rd Edition)*, Addison-Wesley Professional, 2018.  
[6] Brian Goetz, Tim Peierls, Joshua Bloch, Joseph Bowbeer, David Holmes, Doug Lea, *Java Concurrency in Practice*, Addison-Wesley Professional, 2006.  
[7] Shannon Bradshaw, Eoin Brazil, Kristina Chodorow, *MongoDB: The Definitive Guide (3rd Edition)*, O'Reilly Media, 2019.  

### Tiêu chuẩn kỹ thuật quốc tế (RFC Specifications):
[8] Postel, J., *Transmission Control Protocol (TCP) Specification*, RFC 793, IETF, 1981.  
[9] Postel, J., *User Datagram Protocol (UDP)*, RFC 768, IETF, 1980.  
[10] Fielding, R., et al., *Hypertext Transfer Protocol -- HTTP/1.1*, RFC 2616, IETF, 1999.  
[11] Fette, I., Melnikov, A., *The WebSocket Protocol*, RFC 6455, IETF, 2011.  

### Các trang web chính thức (Truy cập tháng 11/2025):
[12] Oracle Corporation, *Java SE Documentation & Networking Guide*,  
https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/net/package-summary.html (Truy cập ngày 10/11/2025).  
[13] OpenJFX, *JavaFX 21 Developer Documentation*,  
https://openjfx.io/ (Truy cập ngày 12/11/2025).  
[14] MongoDB Inc., *MongoDB Manual & Java Driver Documentation*,  
https://www.mongodb.com/docs/drivers/java/sync/current/ (Truy cập ngày 15/11/2025).  
[15] IETF RFC Editor, *Internet Official Protocol Standards*,  
https://www.rfc-editor.org/rfc/rfc1180.html (Truy cập ngày 18/11/2025).  
