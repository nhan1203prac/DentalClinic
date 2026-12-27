package com.dentalclinic.common;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

// Mã trả về chung cho mọi response; frontend dựa vào name() để xử lý, message chỉ là mặc định hiển thị
@Getter
@AllArgsConstructor
public enum ResponseCode {
    SUCCESS(HttpStatus.OK, "Thành công"),

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Dữ liệu không hợp lệ"),
    INVALID_AVATAR_URL(HttpStatus.BAD_REQUEST, "Ảnh đại diện phải là link Cloudinary của phòng khám"),
    INVALID_SCHEDULE(HttpStatus.BAD_REQUEST, "Lịch làm việc không hợp lệ"),
    INVALID_SLOT(HttpStatus.BAD_REQUEST, "Giờ hẹn không nằm trong khung khám còn đặt được"),
    BOOKING_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "Ngày hẹn nằm ngoài khoảng được phép đặt lịch"),
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Yêu cầu không hợp lệ"),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Chưa đăng nhập hoặc phiên đã hết hạn"),
    INVALID_RESET_TOKEN(HttpStatus.BAD_REQUEST, "Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn"),
    WRONG_CURRENT_PASSWORD(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng"),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Tên đăng nhập hoặc mật khẩu không đúng"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập đã hết hạn, hãy đăng nhập lại"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),
    ACCOUNT_LOCKED(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa"),
    ACCOUNT_LOCK_NOT_ALLOWED(HttpStatus.FORBIDDEN, "Chỉ được khóa tài khoản của nhân viên và bác sĩ"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài nguyên"),
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản"),
    STAFF_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy nhân viên"),
    DOCTOR_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy bác sĩ"),
    SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy buổi làm việc"),
    PATIENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ người khám"),
    APPOINTMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy lịch hẹn"),
    EXAM_RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ khám"),
    TREATMENT_PLAN_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy lộ trình điều trị"),
    STEP_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy bước điều trị"),
    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy thông báo"),
    SERVICE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dịch vụ"),
    DOCUMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài liệu"),
    CONVERSATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hội thoại"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức không được hỗ trợ"),
    DATA_CONFLICT(HttpStatus.CONFLICT, "Dữ liệu xung đột với dữ liệu đã có"),
    SCHEDULE_HAS_APPOINTMENTS(HttpStatus.CONFLICT, "Ô lịch đã có lịch hẹn, hãy chuyển sang nghỉ để xử lý lịch hẹn"),
    APPOINTMENT_NOT_CANCELLABLE(HttpStatus.CONFLICT, "Chỉ hủy được lịch đang chờ khám và trước giờ hẹn"),
    APPOINTMENT_NOT_AFFECTED(HttpStatus.CONFLICT,
            "Chỉ hủy được lịch chưa khám bị ảnh hưởng do bác sĩ nghỉ hoặc đổi giờ làm"),
    APPOINTMENT_NOT_CHECKABLE(HttpStatus.CONFLICT, "Chỉ tiếp nhận được lịch đang chờ khám của hôm nay"),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "Không thể chuyển lịch hẹn sang trạng thái này"),
    DOCTOR_BUSY(HttpStatus.CONFLICT, "Bạn đang khám một người khác, hãy hoàn thành lượt đó trước"),
    EXAM_INCOMPLETE(HttpStatus.CONFLICT, "Chưa đủ thông tin để hoàn thành lượt khám"),
    EXAM_NOT_EMPTY(HttpStatus.CONFLICT, "Hồ sơ đã có nội dung nên không trả về hàng chờ được"),
    EXAM_NOT_EDITABLE(HttpStatus.CONFLICT, "Chỉ cập nhật được hồ sơ của lượt đang khám"),
    PLAN_NOT_EDITABLE(HttpStatus.CONFLICT, "Lộ trình đã hoàn thành, không sửa được"),
    STEP_NOT_AVAILABLE(HttpStatus.CONFLICT, "Bước điều trị không còn thực hiện được"),
    SLOT_TAKEN(HttpStatus.CONFLICT, "Khung giờ vừa có người đặt"),
    PATIENT_TIME_CONFLICT(HttpStatus.CONFLICT, "Người khám đã có lịch hẹn khác vào cùng ngày và giờ này"),
    PATIENT_DUPLICATE(HttpStatus.CONFLICT, "Hồ sơ người khám này đã tồn tại, hãy chọn lại trong danh sách"),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "Email đã được tài khoản khác sử dụng"),
    USERNAME_ALREADY_EXISTS(HttpStatus.CONFLICT, "Tên đăng nhập đã được sử dụng"),

    INVALID_DOCUMENT(HttpStatus.BAD_REQUEST, "File tài liệu không hợp lệ"),
    // BR-60
    ASSISTANT_NOT_EXAMINING(HttpStatus.CONFLICT, "Chỉ dùng được cho bệnh nhân đang khám"),
    // BR-64
    QUESTION_TOO_LONG(HttpStatus.BAD_REQUEST, "Câu hỏi quá dài"),
    TOO_MANY_QUESTIONS(HttpStatus.TOO_MANY_REQUESTS, "Bạn hỏi quá nhanh, vui lòng chờ một chút rồi hỏi tiếp"),
    // Gemini hoặc kho vector lỗi, quá thời gian chờ
    AI_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Trợ lý tạm thời không phản hồi, vui lòng thử lại sau"),

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại sau");

    private final HttpStatus status;
    private final String message;
}
