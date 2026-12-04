package et.bunnabank.customer360.controller;

import et.bunnabank.customer360.dto.CreateUserRequest;
import et.bunnabank.customer360.dto.UpdateUserRoleRequest;
import et.bunnabank.customer360.dto.UpdateUserStatusRequest;
import et.bunnabank.customer360.dto.UserDto;
import et.bunnabank.customer360.service.UserAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasAuthority('user:manage')")
public class UserController {

    private final UserAdminService userAdminService;

    public UserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public List<UserDto> list(Authentication authentication) {
        return userAdminService.list(authentication.getName());
    }

    @PostMapping
    public ResponseEntity<UserDto> create(@Valid @RequestBody CreateUserRequest request,
                                         Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userAdminService.create(request, authentication.getName()));
    }

    @PutMapping("/{id}/role")
    public UserDto updateRole(@PathVariable Long id,
                              @Valid @RequestBody UpdateUserRoleRequest request,
                              Authentication authentication) {
        return userAdminService.updateRole(id, request, authentication.getName());
    }

    @PutMapping("/{id}/status")
    public UserDto updateStatus(@PathVariable Long id,
                                @RequestBody UpdateUserStatusRequest request,
                                Authentication authentication) {
        return userAdminService.updateStatus(id, request, authentication.getName());
    }
}
