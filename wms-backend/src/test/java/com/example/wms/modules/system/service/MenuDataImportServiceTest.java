package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.DataImportResponse;
import com.example.wms.modules.system.dto.DictItemResponse;
import com.example.wms.modules.system.dto.DynamicDmlCommand;
import com.example.wms.modules.system.dto.config.ButtonConfigDO;
import com.example.wms.modules.system.dto.config.ColumnConfigDO;
import com.example.wms.modules.system.dto.config.ColumnRuleDO;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MenuDataImportServiceTest {

    private LowCodeAccessService access;
    private DynamicDmlExecutor dmlExecutor;
    private DictService dictService;
    private MenuService menuService;
    private MenuDataImportService importService;

    private SysMenu menu;
    private MenuConfigDO config;
    private ButtonConfigDO button;
    private List<ColumnConfigDO> columns;

    @BeforeEach
    void setUp() {
        access = mock(LowCodeAccessService.class);
        dmlExecutor = mock(DynamicDmlExecutor.class);
        dictService = mock(DictService.class);
        menuService = mock(MenuService.class);
        importService = new MenuDataImportService(access, dmlExecutor, dictService, menuService, new ObjectMapper());

        menu = new SysMenu();
        menu.setId(100L);
        menu.setPageName("物料管理");

        ColumnConfigDO code = new ColumnConfigDO();
        code.setField("item_code");
        code.setColumnName("物料编码");
        code.setControlTypeCode("ControlType_TextBox");
        ColumnRuleDO req = new ColumnRuleDO();
        req.setType("required");
        code.setRules(List.of(req));

        ColumnConfigDO qty = new ColumnConfigDO();
        qty.setField("qty");
        qty.setColumnName("数量");
        qty.setControlTypeCode("ControlType_Number");

        ColumnConfigDO status = new ColumnConfigDO();
        status.setField("status");
        status.setColumnName("状态");
        status.setControlTypeCode("ControlType_Select");
        status.setDataSource("DIC:item_status");

        columns = List.of(code, qty, status);
        config = new MenuConfigDO();
        config.setColumnList(columns);

        button = new ButtonConfigDO();
        button.setButtonCode("btn_import");
        button.setTypeCode(MenuDataImportService.IMPORT_BUTTON_TYPE);
        button.setSqlText("INSERT INTO t_item (item_code, qty, status) VALUES (#{item_code}, #{qty}, #{status})");

        when(access.requireMenu(100L)).thenReturn(menu);
        when(access.readConfig(menu)).thenReturn(config);
        when(access.requireButton(menu, "btn_import", null, null)).thenReturn(button);
        when(access.columnsForScope(config, null, null)).thenReturn(columns);
        when(access.resolveSql(button)).thenReturn(button.getSqlText());

        DictItemResponse enabled = new DictItemResponse();
        enabled.setItemValue("1");
        enabled.setItemName("启用");
        enabled.setStatus(1);
        when(dictService.getDictItemsByTypeCode("item_status")).thenReturn(List.of(enabled));
    }

    @Test
    void buildsTemplateWorkbookWithGuideSheet() throws Exception {
        var download = importService.buildTemplate(100L, "btn_import", null, null, null);
        assertEquals("物料管理_导入模板.xlsx", download.fileName());
        try (XSSFWorkbook wb = new XSSFWorkbook(new java.io.ByteArrayInputStream(download.content()))) {
            assertEquals(2, wb.getNumberOfSheets());
            assertEquals("* 物料编码", wb.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("填写说明", wb.getSheetAt(1).getSheetName());
        }
    }

    @Test
    void previewsValidAndInvalidRowsWithDictionaryMapping() throws Exception {
        byte[] xlsx = createWorkbook(
                new String[]{"* 物料编码", "数量", "状态"},
                new String[]{"M001", "12", "启用"},
                new String[]{"", "abc", "未知状态"}
        );
        MockMultipartFile file = new MockMultipartFile("file", "items.xlsx", "application/octet-stream", xlsx);

        DataImportResponse res = importService.preview(100L, "btn_import", null, null, null, file);
        assertEquals(2, res.getTotalRows());
        assertEquals(1, res.getValidRows());
        assertEquals(1, res.getErrorRows());
        assertFalse(res.getRows().get(1).isValid());
        assertTrue(res.getRows().get(1).getErrors().size() >= 2);
    }

    @Test
    void blocksExecutionWhenStrictModeHasErrorsAndImportsValidWhenSkipInvalid() throws Exception {
        byte[] xlsx = createWorkbook(
                new String[]{"* 物料编码", "数量", "状态"},
                new String[]{"M001", "12", "启用"},
                new String[]{"", "8", "启用"}
        );
        MockMultipartFile file = new MockMultipartFile("file", "items.xlsx", "application/octet-stream", xlsx);

        DataImportResponse strict = importService.execute(100L, "btn_import", null, null, null, false, file, "admin", "127.0.0.1");
        assertEquals(0, strict.getImportedCount());
        assertEquals(1, strict.getErrorRows());
        verify(dmlExecutor, never()).execute(any());

        DataImportResponse partial = importService.execute(100L, "btn_import", null, null, null, true, file, "admin", "127.0.0.1");
        assertEquals(1, partial.getImportedCount());
        ArgumentCaptor<DynamicDmlCommand> captor = ArgumentCaptor.forClass(DynamicDmlCommand.class);
        verify(dmlExecutor, times(1)).execute(captor.capture());
        assertEquals("M001", captor.getValue().getParams().get("item_code"));
        assertEquals("1", captor.getValue().getParams().get("status"));
    }

    @Test
    void rejectsDeleteSqlInImportButton() {
        button.setSqlText("DELETE FROM t_item WHERE id = #{id}");
        when(access.resolveSql(button)).thenReturn(button.getSqlText());
        assertThrows(BusinessException.class, () -> importService.resolveAndValidateImportSql(button));
    }

    private static byte[] createWorkbook(String[] header, String[]... dataRows) throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("导入数据");
            Row h = sheet.createRow(0);
            for (int i = 0; i < header.length; i++) h.createCell(i).setCellValue(header[i]);
            for (int r = 0; r < dataRows.length; r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < dataRows[r].length; c++) row.createCell(c).setCellValue(dataRows[r][c]);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }
}
