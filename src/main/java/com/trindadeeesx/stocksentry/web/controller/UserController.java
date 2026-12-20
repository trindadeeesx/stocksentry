package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.trindadeeesx.stocksentry.application.user.UserService;
import com.trindadeeesx.stocksentry.web.dto.user.CreateUserRequest;
import com.trindadeeesx.stocksentry.web.dto.user.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Users", description = "Team members of the company. ADMIN only.")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @Operation(summary = "Create an operator", description = "Adds an OPERATOR user to the caller's company. E-mails are unique regardless of case.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@RequestBody @Valid CreateUserRequest request) {
        return userService.createOperator(request);
    }

    @Operation(summary = "List users", description = "All users of the caller's company.")
    @GetMapping
    public List<UserResponse> list() {
        return userService.findAll();
    }
}
