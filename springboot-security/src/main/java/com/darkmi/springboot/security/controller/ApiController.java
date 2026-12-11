package com.darkmi.springboot.security.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.darkmi.springboot.security.common.Result;
import com.darkmi.springboot.security.service.UserService;

/**
 * JSON API 演示 @PreAuthorize 方法级授权：权限字符串与 SecurityConfig 的
 * URL 规则、MenuAdvice 菜单标记同源（user:list / order:list）。
 * 两层防护各管一段：anyRequest().authenticated() 挡未登录（401），
 * @PreAuthorize 细分到方法（403）；拒绝时异常逃到过滤器链返回 403 JSON。
 */
@RestController
@RequestMapping("/api")
public class ApiController {

	private final UserService userService;

	public ApiController(UserService userService) {
		this.userService = userService;
	}

	/** 用户列表：需要 user:list 权限（用户 a） */
	@PreAuthorize("hasAuthority('user:list')")
	@GetMapping("/users")
	public Result<List<Map<String, Object>>> listUsers() {
		return Result.success("ok", userService.listUsers());
	}

	/** 订单列表：需要 order:list 权限（用户 b） */
	@PreAuthorize("hasAuthority('order:list')")
	@GetMapping("/orders")
	public Result<List<Map<String, Object>>> listOrders() {
		return Result.success("ok", userService.listOrders());
	}

}
