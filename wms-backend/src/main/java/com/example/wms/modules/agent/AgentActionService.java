package com.example.wms.modules.agent;

import com.example.wms.aspect.OperationAudit;
import com.example.wms.common.WmsTables;
import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DynamicQueryRequest;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.service.LowCodeAccessService;
import com.example.wms.modules.system.service.MenuRevision;
import com.example.wms.modules.system.service.MenuService;
import com.example.wms.utils.SqlParserUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "agent.enabled", havingValue = "true")
@Service
public class AgentActionService {
    public record Option(String code, String name) {}
    public record PreviewRequest(Long menuId, String code, Long id) {}
    public record PreviewResponse(String ticket, long expiresAt, List<String> lines) {}
    private record Ticket(String token, long expiresAt, PreviewRequest request, String revision, String version) {}
    private record Action(String menu, String code, String table, String flag, String lock) {
        boolean matches(ButtonConfigDO button) {
            if (!"ButtonType_OperationButton".equals(button.getTypeCode())
                    || !"sql".equals(button.getButtonConfigType()) || !"single".equals(button.getSelectionMode())
                    || Boolean.TRUE.equals(button.getShowForm()) || Boolean.TRUE.equals(button.getInlineEdit())
                    || !code.equals(button.getButtonCode()) || button.getSqlText() == null) return false;
            String sql = button.getSqlText().trim();
            String expected = "(?i:UPDATE)\\s+" + table + "\\s+(?i:SET)\\s+" + flag
                    + "\\s*=\\s*1\\s+(?i:WHERE)\\s+id\\s*=\\s*#\\{id}";
            return sql.matches(expected) && SqlParserUtil.isSqlSafe(sql);
        }
    }

    private final AgentService agent;
    private final LowCodeAccessService access;
    private final MenuService menus;
    private final JdbcTemplate jdbc;
    private final List<Action> actions = new ArrayList<>();
    // 每个账号只保留最后一次预览，确认时在进入写入逻辑前原子消费。
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();

    public AgentActionService(AgentService agent, LowCodeAccessService access, MenuService menus, JdbcTemplate jdbc,
                              @Value("${agent.copilot.actions:}") String settings) {
        this.agent = agent;
        this.access = access;
        this.menus = menus;
        this.jdbc = jdbc;
        var identifier = Pattern.compile("[a-zA-Z_][a-zA-Z0-9_]{0,63}");
        for (String entry : settings.split(";")) {
            if (entry.isBlank()) continue;
            String[] parts = entry.trim().split(":", -1);
            if (parts.length != 5 || !parts[0].matches("[a-zA-Z0-9_-]+") || !parts[1].matches("[a-zA-Z0-9_-]+")
                    || !identifier.matcher(parts[2]).matches() || parts[2].matches("(?i)(fts_sys_|sys_).*")
                    || !identifier.matcher(parts[3]).matches() || !identifier.matcher(parts[4]).matches()
                    || !parts[3].endsWith("_flag") || parts[3].equalsIgnoreCase(parts[4])
                    || actions.stream().anyMatch(a -> a.menu.equals(parts[0]) && a.code.equals(parts[1]))) {
                throw new IllegalArgumentException("请检查副驾驶单条标记白名单");
            }
            actions.add(new Action(parts[0], parts[1], parts[2], parts[3], parts[4]));
        }
    }

    private SysMenu requireMenu(String user, Long menuId) {
        if (actions.isEmpty() || !agent.enabled(AgentService.Mode.COPILOT, user)) throw denied();
        SysMenu menu = access.requireMenu(menuId);
        if (!"simple".equals(menu.getPageType()) || !Integer.valueOf(1).equals(menu.getStatus())) throw denied();
        var config = access.readConfig(menu);
        if (config.getColumnList() == null || config.getColumnList().stream().noneMatch(c ->
                "id".equals(c.getField()) && Boolean.TRUE.equals(c.getIsPrimaryKey()))) throw denied();
        return menu;
    }

    private BusinessException denied() {
        return new BusinessException("没有可用的副驾驶标记操作");
    }

    private Action action(SysMenu menu, String code) {
        return actions.stream().filter(a -> a.menu.equals(menu.getMenuCode()) && a.code.equals(code)
                && a.table.equals(menu.getTableName())).findFirst().orElseThrow(this::denied);
    }

    private ButtonConfigDO button(SysMenu menu, Action action) {
        var button = access.requireButton(menu, action.code, null, null);
        if (!action.matches(button)) throw denied();
        return button;
    }

    public List<Option> options(String user, Long menuId) {
        List<Option> result = new ArrayList<>();
        if (actions.isEmpty()) return result;
        SysMenu menu;
        try {
            menu = requireMenu(user, menuId);
        } catch (BusinessException ex) {
            return result;
        }
        for (var a : actions) {
            if (!a.menu.equals(menu.getMenuCode()) || !a.table.equals(menu.getTableName())) continue;
            try {
                result.add(new Option(a.code, button(menu, a).getButtonName()));
            } catch (BusinessException ignored) {
                // 仅展示当前账号有权限且符合白名单的动作。
            }
        }
        return result;
    }

    private DynamicQueryRequest byId(PreviewRequest input) {
        var query = new DynamicQueryRequest();
        query.setMenuId(input.menuId);
        query.setParams(new HashMap<>(Map.of("id", input.id)));
        query.setPageNum(1);
        query.setPageSize(1);
        return query;
    }

    private String snapshot(PreviewRequest input, Action action, boolean lock) {
        // 表和列均来自部署白名单，行 ID 永远使用绑定参数。
        String sql = "SELECT update_time FROM " + action.table + " WHERE id = ? AND " + action.flag
                + " = 0 AND " + action.lock + " = 0" + (lock ? " FOR UPDATE" : "");
        if (!SqlParserUtil.isSqlSafe(sql)) throw denied();
        var versions = jdbc.query(sql, (rs, i) -> rs.getString(1), input.id);
        if (versions.size() != 1 || versions.getFirst() == null) {
            throw new BusinessException("记录已锁定、已标记或版本不可用");
        }
        var page = menus.queryDynamicData(byId(input));
        if (page.getTotal() != 1 || page.getRecords().size() != 1
                || !input.id.toString().equals(String.valueOf(page.getRecords().getFirst().get("id")))) {
            throw new BusinessException("当前菜单未命中唯一目标记录");
        }
        return versions.getFirst();
    }

    public PreviewResponse preview(String user, PreviewRequest input) {
        if (input.id == null || input.id <= 0 || input.menuId == null) throw denied();
        var menu = requireMenu(user, input.menuId);
        var action = action(menu, input.code);
        var button = button(menu, action);
        var version = snapshot(input, action, false);
        var ticket = new Ticket(UUID.randomUUID().toString(), System.currentTimeMillis() + 120000,
                input, MenuRevision.of(menu), version);
        tickets.put(user, ticket);
        return new PreviewResponse(ticket.token, ticket.expiresAt, List.of(
                menu.getPageName() + " · " + button.getButtonName(), "仅更新主键 " + input.id + "，共 1 条",
                action.flag + " 从 0 改为 1", "记录版本 " + version));
    }

    @Transactional(rollbackFor = Exception.class)
    public void confirm(String user, String token) {
        Ticket ticket = tickets.get(user);
        if (ticket == null || !ticket.token.equals(token) || !tickets.remove(user, ticket)
                || ticket.expiresAt <= System.currentTimeMillis()) throw new BusinessException("预览已失效，请重新核对");
        var input = ticket.request;
        jdbc.queryForObject("SELECT id FROM " + WmsTables.MENU + " WHERE id = ? FOR UPDATE", Long.class, input.menuId);
        var menu = requireMenu(user, input.menuId);
        var action = action(menu, input.code);
        var button = button(menu, action);
        OperationAudit.recordButton(menu.getPageName(), button, "edit");
        if (OperationAudit.current() != null) OperationAudit.current().target("副驾驶标记 id=" + input.id);
        if (!ticket.revision.equals(MenuRevision.of(menu)) || !ticket.version.equals(snapshot(input, action, true))
                || ticket.expiresAt <= System.currentTimeMillis()) throw new BusinessException("菜单或记录已变化，请重新预览");
        var command = byId(input);
        command.setButtonCode(action.code);
        if (menus.queryDynamicData(command).getTotal() != 1) throw new BusinessException("未更新唯一记录，操作已回滚");
    }

    @Scheduled(fixedDelay = 60000)
    public void expire() {
        long now = System.currentTimeMillis();
        tickets.values().removeIf(ticket -> ticket.expiresAt <= now);
    }
}
