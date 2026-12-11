package com.darkmi.springboot.security.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.darkmi.springboot.security.common.Result;

/**
 * JSON 登录接口（与页面表单登录并存）：POST /auth/login 手动三步认证，
 * 登录态随 JSESSIONID Cookie 保存，后续请求凭 Cookie 恢复。
 * 密码错误抛 BadCredentialsException，由 GlobalExceptionHandler 统一转 401 JSON。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final SecurityContextRepository securityContextRepository;

	public AuthController(AuthenticationManager authenticationManager,
			SecurityContextRepository securityContextRepository) {
		this.authenticationManager = authenticationManager;
		this.securityContextRepository = securityContextRepository;
	}

	public record LoginReq(String username, String password) {
	}

	/** JSON 登录：POST /auth/login，body: {"username":"a","password":"123456"} */
	@PostMapping("/login")
	public Result<Map<String, Object>> login(@RequestBody LoginReq req,
			HttpServletRequest request, HttpServletResponse response) {
		// 1. 交给 AuthenticationManager：内部查库 + BCrypt 比对，失败抛 BadCredentialsException
		Authentication authentication = authenticationManager.authenticate(
				UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));
		// 2. 写入 SecurityContext
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authentication);
		SecurityContextHolder.setContext(context);
		// 3. 保存到 Session，后续请求凭 JSESSIONID Cookie 恢复登录态（Security 6+ 必须手动保存）
		securityContextRepository.saveContext(context, request, response);

		Map<String, Object> data = new LinkedHashMap<>();
		data.put("username", authentication.getName());
		data.put("authorities", authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).toList());
		return Result.success("登录成功", data);
	}

	/** 当前登录人：验证会话恢复是否正常 */
	@GetMapping("/me")
	public Result<Map<String, Object>> me() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		Map<String, Object> data = new LinkedHashMap<>();
		data.put("username", authentication.getName());
		data.put("authorities", authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority).toList());
		return Result.success("ok", data);
	}

}
