package light.house.basic.controller;

import light.house.basic.common.Result;
import light.house.basic.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/auth/login")
    public Result<Map<String, String>> login(@RequestBody Map<String, String> body) {
        String code = body.get("code");
        if (code == null || code.isEmpty()) return Result.fail("code 不能为空");
        return Result.ok(userService.login(code));
    }

    @PostMapping("/user/info")
    public Result<Map<String, Object>> getUserInfo(HttpServletRequest request) {
        String openid = (String) request.getAttribute("openid");
        if (openid == null) return Result.fail("未登录");
        return Result.ok(userService.getUserInfo(openid));
    }
}
