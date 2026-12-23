package com.example.wms.modules.agent;

import com.example.wms.annotation.Log;
import com.example.wms.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "agent.enabled", havingValue = "true")
@RestController
@RequestMapping("/api/agent/actions")
@PreAuthorize("isAuthenticated()")
@RequiredArgsConstructor
public class AgentActionController {
    private final AgentActionService actions;

    @GetMapping("/options")
    public Result<List<AgentActionService.Option>> options(Principal user, @RequestParam Long menuId) {
        return Result.success(actions.options(user.getName(), menuId));
    }

    @PostMapping("/preview")
    public Result<AgentActionService.PreviewResponse> preview(Principal user,
            @RequestBody AgentActionService.PreviewRequest request) {
        return Result.success(actions.preview(user.getName(), request));
    }

    public record ConfirmRequest(String ticket) {}

    @PostMapping("/confirm")
    @Log(module = "业务副驾驶", description = "确认单条标记", businessType = Log.BusinessType.UPDATE,
            isSaveRequestData = false, isSaveResponseData = false)
    public Result<Void> confirm(Principal user, @RequestBody ConfirmRequest request) {
        actions.confirm(user.getName(), request.ticket());
        return Result.success();
    }
}
