package com.company.admin.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.collab.domain.BizTrialFeedback;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizTrialFeedbackMapper;
import com.company.admin.collab.mapper.CollabRefMapper;
import com.company.admin.collab.service.FeedbackService;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 试运行反馈服务实现。
 */
@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

    private static final Set<String> TRACK_STATUSES = Set.of("未处理", "处理中", "已完成", "已上线");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BizTrialFeedbackMapper feedbackMapper;
    private final CollabRefMapper refMapper;

    @Override
    public PageResult<BizTrialFeedback> page(CollabDto.FeedbackQuery query) {
        Page<BizTrialFeedback> page = new Page<>(query.getPageNum(), query.getPageSize());
        IPage<BizTrialFeedback> result = feedbackMapper.selectPage(page, buildWrapper(query));
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    private LambdaQueryWrapper<BizTrialFeedback> buildWrapper(CollabDto.FeedbackQuery query) {
        return new LambdaQueryWrapper<BizTrialFeedback>()
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(BizTrialFeedback::getContent, query.getKeyword())
                        .or().like(BizTrialFeedback::getFeedbackNo, query.getKeyword())
                        .or().like(BizTrialFeedback::getAppName, query.getKeyword()))
                .eq(StringUtils.hasText(query.getFeedbackType()), BizTrialFeedback::getFeedbackType, query.getFeedbackType())
                .eq(StringUtils.hasText(query.getTrackStatus()), BizTrialFeedback::getTrackStatus, query.getTrackStatus())
                .eq(query.getProjectId() != null, BizTrialFeedback::getProjectId, query.getProjectId())
                .like(StringUtils.hasText(query.getAppName()), BizTrialFeedback::getAppName, query.getAppName())
                .orderByDesc(BizTrialFeedback::getId);
    }

    @Override
    public BizTrialFeedback detail(Long id) {
        BizTrialFeedback fb = feedbackMapper.selectById(id);
        BizException.notNull(fb, ResultCode.DATA_NOT_EXIST);
        return fb;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CollabDto.FeedbackSaveReq req) {
        BizTrialFeedback fb = new BizTrialFeedback();
        applyReq(fb, req);
        String type = normalizeType(req.getFeedbackType());
        fb.setFeedbackType(type);
        String trackStatus = StringUtils.hasText(req.getTrackStatus()) ? req.getTrackStatus() : "未处理";
        checkTrackStatus(trackStatus);
        fb.setTrackStatus(trackStatus);
        if (req.getProjectId() != null && refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        if (req.getReportTime() == null) {
            fb.setReportTime(LocalDateTime.now());
        }
        fb.setDelFlag(0);
        // 编号生成：BUG/REQ-yyyyMMdd-0001，唯一键冲突时重试
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = type + "-" + datePart + "-";
        for (int attempt = 0; attempt < 5; attempt++) {
            fb.setId(null);
            fb.setFeedbackNo(nextNo(prefix));
            try {
                feedbackMapper.insert(fb);
                return fb.getId();
            } catch (DuplicateKeyException e) {
                // 并发下重试
            }
        }
        throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "生成反馈编号失败，请重试");
    }

    private String nextNo(String prefix) {
        String max = feedbackMapper.selectMaxFeedbackNo(prefix);
        int next = 1;
        if (max != null && max.length() > prefix.length()) {
            try {
                next = Integer.parseInt(max.substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
                next = 1;
            }
        }
        return prefix + String.format("%04d", next);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CollabDto.FeedbackSaveReq req) {
        BizTrialFeedback exist = detail(id);
        if (req.getProjectId() != null && refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizTrialFeedback update = new BizTrialFeedback();
        update.setId(id);
        update.setProjectId(req.getProjectId());
        update.setAppName(req.getAppName());
        update.setMenuName(req.getMenuName());
        update.setContent(req.getContent());
        update.setFeedbackType(normalizeType(req.getFeedbackType()));
        update.setReporter(req.getReporter());
        update.setReportUnit(req.getReportUnit());
        update.setReportTime(req.getReportTime());
        update.setHandleStatus(req.getHandleStatus());
        if (StringUtils.hasText(req.getTrackStatus())) {
            checkTrackStatus(req.getTrackStatus());
            if (("已完成".equals(req.getTrackStatus()) || "已上线".equals(req.getTrackStatus()))
                    && !StringUtils.hasText(req.getHandleStatus())) {
                throw new BizException(ResultCode.PARAM_ERROR, "状态改为“" + req.getTrackStatus() + "”时处理情况不能为空");
            }
            update.setTrackStatus(req.getTrackStatus());
        }
        feedbackMapper.updateById(update);
        // 保留原编号不变
        if (exist.getFeedbackNo() == null) {
            BizTrialFeedback patch = new BizTrialFeedback();
            patch.setId(id);
            patch.setFeedbackNo("BUG-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-0001");
            feedbackMapper.updateById(patch);
        }
    }

    @Override
    public void delete(Long id) {
        detail(id);
        feedbackMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTrackStatus(Long id, String trackStatus, String handleStatus) {
        detail(id);
        checkTrackStatus(trackStatus);
        if (("已完成".equals(trackStatus) || "已上线".equals(trackStatus)) && !StringUtils.hasText(handleStatus)) {
            throw new BizException(ResultCode.PARAM_ERROR, "状态改为“" + trackStatus + "”时处理情况不能为空");
        }
        BizTrialFeedback update = new BizTrialFeedback();
        update.setId(id);
        update.setTrackStatus(trackStatus);
        if (handleStatus != null) {
            update.setHandleStatus(handleStatus);
        }
        feedbackMapper.updateById(update);
    }

    @Override
    public long countPending() {
        return feedbackMapper.selectCount(new LambdaQueryWrapper<BizTrialFeedback>()
                .in(BizTrialFeedback::getTrackStatus, List.of("未处理", "处理中")));
    }

    // ==================== Excel ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择文件");
        }
        int success = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 中没有工作表");
            }
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 表头为空");
            }
            Map<String, Integer> col = new HashMap<>();
            for (Cell c : header) {
                String name = cellString(c);
                if (name != null) {
                    col.put(name.trim(), c.getColumnIndex());
                }
            }
            Integer contentCol = firstCol(col, "反馈内容", "内容", "content");
            if (contentCol == null) {
                throw new BizException(ResultCode.PARAM_ERROR, "Excel 缺少“反馈内容”列");
            }
            Integer projectCol = firstCol(col, "项目ID", "projectId");
            Integer appCol = firstCol(col, "应用", "应用名称", "appName");
            Integer menuCol = firstCol(col, "菜单", "菜单名称", "menuName");
            Integer typeCol = firstCol(col, "类型", "反馈类型", "feedbackType");
            Integer reporterCol = firstCol(col, "反馈人", "reporter");
            Integer unitCol = firstCol(col, "反馈单位", "单位", "reportUnit");
            Integer timeCol = firstCol(col, "反馈时间", "reportTime");
            Integer handleCol = firstCol(col, "处理情况", "handleStatus");
            Integer trackCol = firstCol(col, "跟踪状态", "trackStatus");

            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                String content = value(row, contentCol);
                if (!StringUtils.hasText(content)) {
                    continue;
                }
                try {
                    CollabDto.FeedbackSaveReq req = new CollabDto.FeedbackSaveReq();
                    req.setContent(content.trim());
                    String pid = value(row, projectCol);
                    if (StringUtils.hasText(pid)) {
                        req.setProjectId(Long.valueOf(pid.trim()));
                    }
                    req.setAppName(value(row, appCol));
                    req.setMenuName(value(row, menuCol));
                    req.setFeedbackType(value(row, typeCol));
                    req.setReporter(value(row, reporterCol));
                    req.setReportUnit(value(row, unitCol));
                    req.setReportTime(parseDateTime(row, timeCol));
                    req.setHandleStatus(value(row, handleCol));
                    String track = value(row, trackCol);
                    req.setTrackStatus(StringUtils.hasText(track) ? track.trim() : "未处理");
                    create(req);
                    success++;
                } catch (Exception ex) {
                    failed++;
                    errors.add("第" + (i + 1) + "行：" + ex.getMessage());
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ResultCode.PARAM_ERROR, "Excel 解析失败：" + e.getMessage());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("failed", failed);
        result.put("errors", errors);
        return result;
    }

    @Override
    public byte[] exportExcel(CollabDto.FeedbackQuery query) {
        List<BizTrialFeedback> list = feedbackMapper.selectList(buildWrapper(query));
        Map<Long, String> projectNames = new HashMap<>();
        refMapper.selectAllProjects().forEach(p -> {
            if (p.get("id") != null) {
                projectNames.put(Long.valueOf(p.get("id").toString()), String.valueOf(p.get("name")));
            }
        });
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("试运行反馈");
            String[] headers = {"编号", "项目", "应用", "菜单", "反馈内容", "类型", "反馈人", "反馈单位", "反馈时间", "处理情况", "跟踪状态"};
            CellStyle style = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            style.setFont(font);
            Row h = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(style);
                sheet.setColumnWidth(i, 20 * 256);
            }
            int idx = 1;
            for (BizTrialFeedback fb : list) {
                Row r = sheet.createRow(idx++);
                r.createCell(0).setCellValue(nvl(fb.getFeedbackNo()));
                r.createCell(1).setCellValue(nvl(projectNames.get(fb.getProjectId())));
                r.createCell(2).setCellValue(nvl(fb.getAppName()));
                r.createCell(3).setCellValue(nvl(fb.getMenuName()));
                r.createCell(4).setCellValue(nvl(fb.getContent()));
                r.createCell(5).setCellValue(nvl(fb.getFeedbackType()));
                r.createCell(6).setCellValue(nvl(fb.getReporter()));
                r.createCell(7).setCellValue(nvl(fb.getReportUnit()));
                r.createCell(8).setCellValue(fb.getReportTime() == null ? "" : fb.getReportTime().format(DATE_TIME));
                r.createCell(9).setCellValue(nvl(fb.getHandleStatus()));
                r.createCell(10).setCellValue(nvl(fb.getTrackStatus()));
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BizException(ResultCode.SERVER_ERROR, "导出失败：" + e.getMessage());
        }
    }

    // ==================== 私有工具 ====================

    private void applyReq(BizTrialFeedback fb, CollabDto.FeedbackSaveReq req) {
        fb.setProjectId(req.getProjectId());
        fb.setAppName(req.getAppName());
        fb.setMenuName(req.getMenuName());
        fb.setContent(req.getContent());
        fb.setReporter(req.getReporter());
        fb.setReportUnit(req.getReportUnit());
        fb.setReportTime(req.getReportTime());
        fb.setHandleStatus(req.getHandleStatus());
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            return "BUG";
        }
        String t = type.trim().toUpperCase();
        if ("缺陷".equals(t) || "问题".equals(t) || "BUG".equals(t)) {
            return "BUG";
        }
        if ("需求".equals(t) || "REQ".equals(t) || "REQUIREMENT".equals(t)) {
            return "REQ";
        }
        throw new BizException(ResultCode.PARAM_ERROR, "反馈类型只能为 BUG 或 REQ");
    }

    private void checkTrackStatus(String status) {
        if (!TRACK_STATUSES.contains(status)) {
            throw new BizException(ResultCode.PARAM_ERROR, "跟踪状态只能为 未处理/处理中/已完成/已上线");
        }
    }

    private Integer firstCol(Map<String, Integer> col, String... names) {
        for (String n : names) {
            if (col.containsKey(n)) {
                return col.get(n);
            }
        }
        return null;
    }

    private String cellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.STRING) {
            return cell.getStringCellValue();
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            return new BigDecimal(String.valueOf(cell.getNumericCellValue())).stripTrailingZeros().toPlainString();
        }
        return null;
    }

    private String value(Row row, Integer col) {
        if (col == null) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield cell.getLocalDateTimeCellValue().format(DATE_TIME);
                }
                yield new BigDecimal(String.valueOf(cell.getNumericCellValue())).stripTrailingZeros().toPlainString();
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    private LocalDateTime parseDateTime(Row row, Integer col) {
        if (col == null) {
            return null;
        }
        Cell cell = row.getCell(col);
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue();
        }
        String text = value(row, col);
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String t = text.trim();
        try {
            if (t.length() == 10) {
                return LocalDate.parse(t).atStartOfDay();
            }
            if (t.length() == 16) {
                return LocalDateTime.parse(t, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            }
            return LocalDateTime.parse(t, DATE_TIME);
        } catch (Exception e) {
            return null;
        }
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}