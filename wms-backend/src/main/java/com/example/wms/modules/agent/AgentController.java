package com.example.wms.modules.agent;

import com.example.wms.common.Result;
import com.example.wms.security.AuthExpressions;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "agent.enabled", havingValue = "true")
@RestController
@RequestMapping("/api/agent")
@PreAuthorize("isAuthenticated()")
public class AgentController {
    private final AgentService service;

    public AgentController(AgentService service) {
        this.service = service;
    }

    public record AgentRequest(String prompt, String context, long version) {}

    @GetMapping("/capabilities")
    public Result<Map<String, Object>> capabilities(Principal principal) {
        return Result.success(Map.of("version", service.profileVersion(principal.getName()),
                "personal", service.personal(principal.getName()),
                "designer", service.enabled(AgentService.Mode.DESIGNER, principal.getName()),
                "copilot", service.enabled(AgentService.Mode.COPILOT, principal.getName())));
    }

    public record MenuPlanRequest(String prompt, String context, String table, long version) {}

    @PostMapping("/plan")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<MenuPlanResponse> plan(Principal principal, @RequestBody MenuPlanRequest request) {
        try {
            return Result.success(service.plan(principal.getName(), request.prompt(), request.context(), request.table(), request.version()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return Result.error(ex.getMessage());
        }
    }

    @GetMapping("/tables")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<java.util.List<String>> tables(Principal principal) {
        return Result.success(service.designer(principal.getName()).tables());
    }

    @GetMapping("/fields")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<java.util.List<String>> fields(Principal principal, @RequestParam String table) {
        return Result.success(service.designer(principal.getName()).fields(table));
    }

    @GetMapping("/profile")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<DesignerProfiles.ProfileResponse> profile(Principal principal) {
        return Result.success(service.designer(principal.getName()).describe(principal.getName()));
    }

    @PostMapping("/profile")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<Void> save(Principal principal, @RequestBody DesignerProfiles.ProfileRequest request) {
        service.designer(principal.getName()).save(principal.getName(), request);
        return Result.success();
    }

    @DeleteMapping("/profile")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<Void> clear(Principal principal) {
        service.designer(principal.getName()).clear(principal.getName());
        return Result.success();
    }

    @PostMapping("/draft")
    @PreAuthorize(AuthExpressions.MENU)
    public Result<String> draft(Principal principal, @RequestBody AgentRequest request) {
        return answer(AgentService.Mode.DESIGNER, principal, request);
    }

    @PostMapping("/ask")
    public Result<String> ask(Principal principal, @RequestBody AgentRequest request) {
        return answer(AgentService.Mode.COPILOT, principal, request);
    }

    private Result<String> answer(AgentService.Mode mode, Principal principal, AgentRequest request) {
        try {
            return Result.success(service.ask(mode, principal.getName(), request.prompt(), request.context(), request.version()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return Result.error(ex.getMessage());
        }
    }
}
