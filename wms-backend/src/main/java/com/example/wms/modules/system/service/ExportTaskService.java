package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.example.wms.common.WmsTables;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.ExportTaskResponse;
import com.example.wms.modules.system.dto.LargeDataExportRequest;
import com.example.wms.security.LoginUser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Executor;

@Slf4j
@Service
public class ExportTaskService {
    private static final String TABLE = WmsTables.EXPORT_TASK;
    private final JdbcTemplate jdbc;
    private final MenuService menus;
    private final ObjectMapper mapper;
    private final Executor executor;
    private final Path root;
    private final int retention;

    public ExportTaskService(JdbcTemplate jdbc, MenuService menus, ObjectMapper mapper,
                             @Qualifier("exportExecutor") Executor executor,
                             @Value("${export.file-dir:./export}") String dir,
                             @Value("${export.file-retention-days:7}") int retention) {
        this.jdbc = jdbc;
        this.menus = menus;
        this.mapper = mapper;
        this.executor = new DelegatingSecurityContextExecutor(executor);
        this.root = Path.of(dir).toAbsolutePath().normalize();
        this.retention = Math.max(1, retention);
    }

    private LoginUser owner() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof LoginUser user)
                || user.getUserId() == null) throw new BusinessException("请重新登录");
        return user;
    }

    public String submit(LargeDataExportRequest request) {
        var user = owner();
        if (!"all".equals(request.getExportMode())) throw new BusinessException("后台任务仅支持全部数据");
        var plan = menus.planWorkbook(request);
        long id = IdWorker.getId();
        String json;
        try {
            json = mapper.writeValueAsString(request);
        } catch (JsonProcessingException e) {
            throw new BusinessException("导出参数格式错误");
        }
        if (json.length() > 65536) throw new BusinessException("导出条件过长");
        String revision = MenuRevision.of(plan.menu());
        jdbc.update("INSERT INTO " + TABLE + " (id,task_name,menu_id,export_mode,include_detail,status,"
                + "owner_id,created_by,created_time,request_json,menu_revision,heartbeat)"
                + " VALUES(?,?,?,'all',?,'pending',?,?,NOW(),?,?,NOW())",
                id, plan.menu().getPageName(), plan.menu().getId(), Boolean.TRUE.equals(request.getIncludeDetailTables()),
                user.getUserId(), user.getUsername(), json, revision);
        try {
            executor.execute(() -> execute(id, request, revision));
        } catch (java.util.concurrent.RejectedExecutionException e) {
            fail(id, "后台队列已满，请稍后重试");
        }
        return String.valueOf(id);
    }

    private void execute(long id, LargeDataExportRequest request, String revision) {
        Path file = file(id);
        boolean completed = false;
        boolean acquired = false;
        boolean created = false;
        try {
            if (jdbc.update("UPDATE " + TABLE + " SET status='processing',start_time=NOW(),heartbeat=NOW()"
                    + " WHERE id=? AND status='pending'", id) == 0) return;
            menus.acquireExportSlot();
            acquired = true;
            var plan = menus.planWorkbook(request);
            if (!revision.equals(MenuRevision.of(plan.menu()))) throw new BusinessException("菜单已变更，请重新发起导出");
            Long total = new NamedParameterJdbcTemplate(jdbc).queryForObject(
                    "SELECT COUNT(*) FROM (" + plan.sql() + ") export_count", plan.params(), Long.class);
            if (total == null || total > 1048575) throw new BusinessException("超出工作表行数，请缩小查询范围");
            if (jdbc.update("UPDATE " + TABLE + " SET total_count=?,heartbeat=NOW() WHERE id=? AND status='processing'",
                    total, id) == 0) return;
            Files.createDirectories(root);
            try (var output = Files.newOutputStream(file, java.nio.file.StandardOpenOption.CREATE_NEW)) {
                created = true;
                menus.writeWorkbook(plan, output, count -> {
                    if (jdbc.update("UPDATE " + TABLE + " SET exported_count=?,heartbeat=NOW()"
                            + " WHERE id=? AND status='processing'", count, id) == 0) throw new CancellationException();
                });
            }
            completed = jdbc.update("UPDATE " + TABLE + " SET status='completed',end_time=NOW(),total_count=exported_count"
                    + " WHERE id=? AND status='processing'", id) == 1;
        } catch (CancellationException ignored) {
            // 取消接口已原子地更新任务状态。
        } catch (Exception e) {
            log.warn("后台导出失败 taskId={}", id, e);
            fail(id, e instanceof BusinessException ? e.getMessage() : "生成文件失败，请重试");
        } finally {
            if (acquired) menus.releaseExportSlot();
            if (created && !completed) removeFile(id);
        }
    }

    private void fail(long id, String message) {
        jdbc.update("UPDATE " + TABLE + " SET status='failed',error_message=?,end_time=NOW()"
                + " WHERE id=? AND status IN ('pending','processing')", message, id);
    }

    public List<ExportTaskResponse> list() {
        return jdbc.query("SELECT id,task_name,status,exported_count,total_count,error_message,created_time FROM "
                + TABLE + " WHERE owner_id=? AND deleted=0 ORDER BY created_time DESC,id DESC LIMIT 50",
                (rs, i) -> new ExportTaskResponse(rs.getString(1), rs.getString(2), rs.getString(3), rs.getInt(4),
                        rs.getInt(5), rs.getString(6), rs.getTimestamp(7).toLocalDateTime()), owner().getUserId());
    }

    public void cancel(long id) {
        if (jdbc.update("UPDATE " + TABLE + " SET status='cancelled',end_time=NOW() WHERE id=? AND owner_id=?"
                + " AND deleted=0 AND status IN ('pending','processing')", id, owner().getUserId()) != 1) {
            throw new BusinessException("没有可取消的任务");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(long id) {
        if (jdbc.update("UPDATE " + TABLE + " SET deleted=1,request_json=NULL WHERE id=? AND owner_id=?"
                + " AND deleted=0 AND status IN ('completed','failed','cancelled')", id, owner().getUserId()) != 1) {
            throw new BusinessException("任务不存在或尚未结束，无法删除");
        }
        if (!removeFile(id)) throw new BusinessException("删除导出文件失败，请稍后重试");
    }

    private record Saved(String status, String revision, LargeDataExportRequest request) {}

    private Saved saved(long id) {
        var rows = jdbc.query("SELECT status,menu_revision,request_json FROM " + TABLE
                + " WHERE id=? AND owner_id=? AND deleted=0", (rs, i) -> {
            try {
                return new Saved(rs.getString(1), rs.getString(2), mapper.readValue(rs.getString(3), LargeDataExportRequest.class));
            } catch (JsonProcessingException e) {
                throw new BusinessException("任务参数已失效");
            }
        }, id, owner().getUserId());
        if (rows.isEmpty()) throw new BusinessException("任务不存在");
        return rows.get(0);
    }

    public String retry(long id) {
        var task = saved(id);
        if (!List.of("failed", "cancelled").contains(task.status())) throw new BusinessException("该任务不可重试");
        if (!task.revision().equals(MenuRevision.of(menus.planWorkbook(task.request()).menu()))) {
            throw new BusinessException("菜单已变更，请重新发起导出");
        }
        return submit(task.request());
    }

    public Path download(long id) {
        var task = saved(id);
        if (!"completed".equals(task.status()) || !Files.isRegularFile(file(id))) throw new BusinessException("文件不可用");
        var plan = menus.planWorkbook(task.request());
        if (!task.revision().equals(MenuRevision.of(plan.menu()))) throw new BusinessException("菜单已变更，请重新导出");
        return file(id);
    }

    private Path file(long id) {
        return root.resolve("wms-" + id + ".xlsx");
    }

    private boolean removeFile(long id) {
        try {
            Files.deleteIfExists(file(id));
            return true;
        } catch (IOException e) {
            log.warn("清理导出文件失败 taskId={}", id, e);
            return false;
        }
    }

    @Scheduled(initialDelay = 60000, fixedDelay = 300000)
    public void cleanup() {
        jdbc.update("UPDATE " + TABLE + " SET status='failed',error_message='任务中断，请重试',end_time=NOW()"
                + " WHERE status IN ('pending','processing') AND heartbeat<? AND owner_id IS NOT NULL",
                LocalDateTime.now().minusHours(1));
        var ids = jdbc.queryForList("SELECT id FROM " + TABLE
                + " WHERE deleted=0 AND owner_id IS NOT NULL AND end_time<? LIMIT 200",
                Long.class, LocalDateTime.now().minusDays(retention));
        for (long id : ids) {
            if (removeFile(id)) jdbc.update("UPDATE " + TABLE + " SET deleted=1,request_json=NULL WHERE id=?", id);
        }
    }
}
