package com.darkmi.springboot.security.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.darkmi.springboot.security.common.Result;

/**
 * JSON API 全局异常处理。
 * 只处理登录失败（用户不存在会被 DaoAuthenticationProvider 包装成坏凭证，防用户枚举，
 * 对外统一"用户名或密码错误"）；不处理 AccessDeniedException ——
 * @PreAuthorize 的拒绝要逃出 DispatcherServlet 交给过滤器链的分流处理器返回 403 JSON。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	/**
	 * 登录失败：统一转成 HTTP 401 + Result(401)，body 与状态码双通道一致。
	 */
	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<Result<Void>> handleBadCredentials(BadCredentialsException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(Result.error(401, "用户名或密码错误"));
	}

}
