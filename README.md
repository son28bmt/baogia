# Báo giá trứng vịt (Android)

Ứng dụng native Kotlin + Jetpack Compose + Room, hoạt động offline hoàn toàn.

## Chức năng

- Tạo báo giá mới với size mặc định 17–24; giá được nhập bằng bàn phím số.
- Giá cũ tự lấy từ báo giá gần nhất; tăng/giảm 100đ cho toàn bộ size.
- Hiển thị giá cũ, giá mới và chênh lệch.
- Xuất bảng thành PNG và mở Android Share Sheet (Zalo xuất hiện nếu đã cài trên máy).
- Lịch sử theo ngày: xem lại, dùng lại, xóa có xác nhận.
- Thêm/xóa size, sửa ghi chú cuối.
- Sao lưu/khôi phục toàn bộ lịch sử qua JSON.
- Nháp được lưu vào SharedPreferences ngay khi người dùng thay đổi giá hoặc ghi chú.

## Mở và chạy

Mở thư mục `D:\baogia` bằng Android Studio, chờ Gradle sync, sau đó chạy module `app` trên máy Android API 26 trở lên.
