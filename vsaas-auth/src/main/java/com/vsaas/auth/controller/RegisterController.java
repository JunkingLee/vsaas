package com.vsaas.auth.controller;

import com.vsaas.auth.dto.RegisterRequest;
import com.vsaas.auth.service.RegisterService;
import com.vsaas.common.core.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 租户自助注册（公开接口）。 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class RegisterController {

    private final RegisterService registerService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody RegisterRequest req) {
        return Result.success(registerService.register(req));
    }
}
