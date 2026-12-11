package com.darkmi.springboot.security.config;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatchers;

/**
 * Spring Security 装配：页面与 JSON API 双轨并存。
 * <p>
 * 页面路径保持现状：表单登录、URL 级权限拦截（/users 需 user:list、/orders 需 order:list）、
 * 越权转发 403 页，CSRF 默认开启（Thymeleaf th:action 自动携带 token）。
 * <p>
 * JSON API 路径（/auth/**、/api/**）：未登录返回 401 JSON、越权返回 403 JSON；
 * /auth/login permitAll 且豁免 CSRF，供 curl/前端直接 POST 登录；
 * @EnableMethodSecurity 开启 @PreAuthorize 方法级授权（Api演示端点）。
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	/** JSON API 路径：401/403 统一返回 JSON，其余路径保持页面行为（302 / 403 页） */
	private static final RequestMatcher API_MATCHER = RequestMatchers.anyOf(
			PathPatternRequestMatcher.withDefaults().matcher("/auth/**"),
			PathPatternRequestMatcher.withDefaults().matcher("/api/**"));

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http,
			SecurityContextRepository securityContextRepository) throws Exception {
		// 页面分支的未登录/越权处理：与 formLogin 默认入口点、accessDeniedPage("/403") 内部实现同一对类
		LoginUrlAuthenticationEntryPoint pageEntryPoint = new LoginUrlAuthenticationEntryPoint("/login");
		AccessDeniedHandlerImpl pageAccessDenied = new AccessDeniedHandlerImpl();
		pageAccessDenied.setErrorPage("/403");

		http
			// JSON 登录接口无 Cookie 凭证上下文，豁免 CSRF；页面表单 / logout 仍受保护
			.csrf(csrf -> csrf.ignoringRequestMatchers("/auth/**"))
			.authorizeHttpRequests(auth -> auth
				// 登录页与静态资源放行
				.requestMatchers("/login", "/css/**", "/favicon.ico").permitAll()
				// JSON 登录接口放行；/auth/me 仍要求登录（未登录 → 401 JSON）
				.requestMatchers("/auth/login").permitAll()
				// 用户管理：仅 user_admin 角色（用户 a）对应的权限
				.requestMatchers("/users", "/users/**").hasAuthority("user:list")
				// 订单管理：仅 order_admin 角色（用户 b）对应的权限
				.requestMatchers("/orders", "/orders/**").hasAuthority("order:list")
				// 其余（含个人中心、/403、/auth/me、/api/**）要求已登录
				.anyRequest().authenticated())
			// Controller 手动保存登录态与过滤器加载共用同一实例（requireExplicitSave 默认开启）
			.securityContext(sc -> sc.securityContextRepository(securityContextRepository))
			.formLogin(form -> form
				// 自定义登录页；POST /login 由框架处理，失败重定向 /login?error
				.loginPage("/login")
				.defaultSuccessUrl("/", true)
				.permitAll())
			.logout(logout -> logout
				// 默认处理 POST /logout，成功后回登录页
				.logoutSuccessUrl("/login"))
			.exceptionHandling(ex -> {
				// 未登录：API → 401 JSON；页面 → 302 /login（与原行为一致）
				ex.authenticationEntryPoint((request, response, authEx) -> {
					if (API_MATCHER.matches(request)) {
						writeJson(response, 401, "未登录或会话已过期");
					}
					else {
						pageEntryPoint.commence(request, response, authEx);
					}
				});
				// 越权：API → 403 JSON；页面 → 转发 /403 页（与原 accessDeniedPage 一致）
				ex.accessDeniedHandler((request, response, accessEx) -> {
					if (API_MATCHER.matches(request)) {
						writeJson(response, 403, "没有访问权限");
					}
					else {
						pageAccessDenied.handle(request, response, accessEx);
					}
				});
			});
		return http.build();
	}

	/**
	 * 认证管理器：自动使用容器中的 DemoUserDetailsService 与 PasswordEncoder，
	 * 供 AuthController 手动调用完成 JSON 登录。
	 */
	@Bean
	public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
		return configuration.getAuthenticationManager();
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		// BCrypt 自带随机盐，密码哈希由 DataInitializer 生成
		return new BCryptPasswordEncoder();
	}

	/**
	 * 登录成功后手动保存会话用（Security 6+ 不再把 Controller 里设置的上下文自动写入 Session）。
	 */
	@Bean
	public SecurityContextRepository securityContextRepository() {
		return new HttpSessionSecurityContextRepository();
	}

	/** 按笔记约定写 401/403 JSON：HTTP 状态与 body 里的 code 一致 */
	private static void writeJson(HttpServletResponse response, int code, String msg) throws IOException {
		response.setStatus(code);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}");
	}

}
