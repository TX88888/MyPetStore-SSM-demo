package org.csu.mypetstore.controller;

import org.csu.mypetstore.dto.UserReadResult;
import org.csu.mypetstore.service.UserService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 用户读取演示接口：按登录名返回可展示的 JSON，仅用于验证 Entity/Mapper/Service 链路。
 */
@Controller
@Profile("dev")
public class UserDemoController {

    private final UserService userService;

    public UserDemoController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 按登录名查询用户展示信息。
     *
     * @param username 登录名，默认 alice
     * @return 命中返回 200 与 UserReadResult 的 JSON，未命中返回 404
     */
    @GetMapping("/demo/user")
    @ResponseBody
    public ResponseEntity<UserReadResult> user(
            @RequestParam(name = "username", defaultValue = "alice") String username) {
        return userService.findByUsername(username)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
