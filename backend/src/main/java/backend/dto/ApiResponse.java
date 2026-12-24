package backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
		boolean success,
		T data,
		String message,
		Map<String, Object> meta,
		Instant timestamp
) {

	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, data, null, null, Instant.now());
	}

	public static <T> ApiResponse<T> ok(T data, Map<String, Object> meta) {
		return new ApiResponse<>(true, data, null, meta, Instant.now());
	}

	public static <T> ApiResponse<T> ok(T data, String message, Map<String, Object> meta) {
		return new ApiResponse<>(true, data, message, meta, Instant.now());
	}

	public static <T> ApiResponse<T> error(String message) {
		return new ApiResponse<>(false, null, message, null, Instant.now());
	}

	public static <T> ApiResponse<T> error(String message, Map<String, Object> meta) {
		return new ApiResponse<>(false, null, message, meta, Instant.now());
	}
}
