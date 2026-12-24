package com.company.admin.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.collab.domain.BizDocument;
import com.company.admin.collab.domain.BizDocumentChangeNotice;
import com.company.admin.collab.domain.BizDocumentVersion;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizDocumentChangeNoticeMapper;
import com.company.admin.collab.mapper.BizDocumentMapper;
import com.company.admin.collab.mapper.BizDocumentVersionMapper;
import com.company.admin.collab.mapper.CollabRefMapper;
import com.company.admin.collab.service.DocumentService;
import com.company.admin.collab.service.NotificationService;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.framework.storage.FileObject;
import com.company.admin.framework.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 文档服务实现：元数据与文件两步上传，文件通过 FileStorage 抽象存储（local/minio 可切换）。
 */
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyyMM");

    private final BizDocumentMapper documentMapper;
    private final BizDocumentVersionMapper versionMapper;
    private final BizDocumentChangeNoticeMapper noticeMapper;
    private final CollabRefMapper refMapper;
    private final NotificationService notificationService;
    private final FileStorage fileStorage;

    @Override
    public PageResult<BizDocument> page(CollabDto.DocumentQuery query) {
        Page<BizDocument> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizDocument> wrapper = new LambdaQueryWrapper<BizDocument>()
                .eq(query.getProjectId() != null, BizDocument::getProjectId, query.getProjectId())
                .like(StringUtils.hasText(query.getName()), BizDocument::getName, query.getName())
                .eq(StringUtils.hasText(query.getCategory()), BizDocument::getCategory, query.getCategory())
                .eq(query.getStatus() != null, BizDocument::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getReviewStatus()), BizDocument::getReviewStatus, query.getReviewStatus())
                .orderByDesc(BizDocument::getId);
        IPage<BizDocument> result = documentMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    @Override
    public BizDocument detail(Long id) {
        return getDoc(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMeta(CollabDto.DocumentSaveReq req) {
        if (req.getProjectId() == null || refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizDocument doc = new BizDocument();
        doc.setName(req.getName());
        doc.setDescription(req.getDescription());
        doc.setProjectId(req.getProjectId());
        doc.setCategory(StringUtils.hasText(req.getCategory()) ? req.getCategory() : "OTHER");
        doc.setSecurityLevel(req.getSecurityLevel());
        doc.setCurrentVersion(0);
        doc.setUploaderId(LoginHelper.getUserId());
        doc.setStatus(0);
        doc.setReviewStatus("PENDING");
        doc.setFileSize(0L);
        doc.setDelFlag(0);
        documentMapper.insert(doc);
        return doc.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMeta(Long id, CollabDto.DocumentSaveReq req) {
        getDoc(id);
        if (req.getProjectId() != null && refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizDocument update = new BizDocument();
        update.setId(id);
        update.setName(req.getName());
        update.setDescription(req.getDescription());
        update.setProjectId(req.getProjectId());
        update.setCategory(req.getCategory());
        update.setSecurityLevel(req.getSecurityLevel());
        documentMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getDoc(id);
        documentMapper.deleteById(id);
        versionMapper.delete(new LambdaQueryWrapper<BizDocumentVersion>().eq(BizDocumentVersion::getDocumentId, id));
        noticeMapper.delete(new LambdaQueryWrapper<BizDocumentChangeNotice>().eq(BizDocumentChangeNotice::getDocumentId, id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizDocumentVersion uploadVersion(Long id, MultipartFile file, String note) {
        BizDocument doc = getDoc(id);
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择要上传的文件");
        }
        String original = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "file";
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0) {
            ext = original.substring(dot + 1).toLowerCase();
        }
        String key = "pm/" + LocalDateTime.now().format(MONTH) + "/" + UUID.randomUUID().toString().replace("-", "")
                + (ext.isEmpty() ? "" : "." + ext);
        String contentType = file.getContentType();
        try (InputStream in = file.getInputStream()) {
            fileStorage.store(key, in, file.getSize(), contentType);
        } catch (IOException e) {
            throw new BizException(ResultCode.SERVER_ERROR, "文件上传失败：" + e.getMessage());
        }
        int nextVersion = (doc.getCurrentVersion() == null ? 0 : doc.getCurrentVersion()) + 1;
        BizDocumentVersion version = new BizDocumentVersion();
        version.setDocumentId(id);
        version.setVersion(nextVersion);
        version.setNote(note);
        version.setFilePath(key);
        version.setFileSize(file.getSize());
        version.setFileType(StringUtils.hasText(contentType) ? contentType : ext);
        version.setStorageType(fileStorage.type());
        version.setUploaderId(LoginHelper.getUserId());
        version.setDelFlag(0);
        versionMapper.insert(version);

        BizDocument update = new BizDocument();
        update.setId(id);
        update.setFilePath(key);
        update.setFileSize(file.getSize());
        update.setFileType(version.getFileType());
        update.setStorageType(fileStorage.type());
        update.setCurrentVersion(nextVersion);
        update.setUploaderId(LoginHelper.getUserId());
        documentMapper.updateById(update);

        // 项目成员变更通知（不含上传人本人）
        Long uploader = LoginHelper.getUserId();
        List<Long> memberIds = refMapper.selectProjectMemberUserIds(doc.getProjectId()).stream()
                .filter(uid -> !Objects.equals(uid, uploader)).distinct().toList();
        for (Long uid : memberIds) {
            BizDocumentChangeNotice notice = new BizDocumentChangeNotice();
            notice.setDocumentId(id);
            notice.setVersion(nextVersion);
            notice.setUserId(uid);
            notice.setIsRead(0);
            notice.setDelFlag(0);
            noticeMapper.insert(notice);
        }
        notificationService.sendToUsers(memberIds, "文档更新：" + doc.getName(),
                "文档《" + doc.getName() + "》更新至 v" + nextVersion, "DOCUMENT", "DOCUMENT", id, "/document/" + id);
        return version;
    }

    @Override
    public List<BizDocumentVersion> versions(Long id) {
        getDoc(id);
        return versionMapper.selectList(new LambdaQueryWrapper<BizDocumentVersion>()
                .eq(BizDocumentVersion::getDocumentId, id).orderByDesc(BizDocumentVersion::getVersion));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BizDocumentVersion restoreVersion(Long id, Long versionId) {
        BizDocument doc = getDoc(id);
        BizDocumentVersion source = versionMapper.selectById(versionId);
        BizException.notNull(source, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(source.getDocumentId(), id)) {
            throw new BizException(ResultCode.PARAM_ERROR, "版本不属于该文档");
        }
        if (!fileStorage.exists(source.getFilePath())) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "原版本文件不存在，无法恢复");
        }
        String ext = "";
        int dot = source.getFilePath().lastIndexOf('.');
        if (dot >= 0) {
            ext = source.getFilePath().substring(dot);
        }
        String key = "pm/" + LocalDateTime.now().format(MONTH) + "/" + UUID.randomUUID().toString().replace("-", "") + ext;
        fileStorage.copy(source.getFilePath(), key);
        int nextVersion = (doc.getCurrentVersion() == null ? 0 : doc.getCurrentVersion()) + 1;
        BizDocumentVersion version = new BizDocumentVersion();
        version.setDocumentId(id);
        version.setVersion(nextVersion);
        version.setNote("恢复自 v" + source.getVersion());
        version.setFilePath(key);
        version.setFileSize(source.getFileSize());
        version.setFileType(source.getFileType());
        version.setStorageType(fileStorage.type());
        version.setUploaderId(LoginHelper.getUserId());
        version.setDelFlag(0);
        versionMapper.insert(version);

        BizDocument update = new BizDocument();
        update.setId(id);
        update.setFilePath(key);
        update.setFileSize(source.getFileSize());
        update.setFileType(source.getFileType());
        update.setStorageType(fileStorage.type());
        update.setCurrentVersion(nextVersion);
        documentMapper.updateById(update);
        return version;
    }

    @Override
    public FileDownload download(Long id, Integer version) {
        BizDocument doc = getDoc(id);
        BizDocumentVersion target = null;
        if (version != null) {
            target = versionMapper.selectOne(new LambdaQueryWrapper<BizDocumentVersion>()
                    .eq(BizDocumentVersion::getDocumentId, id)
                    .eq(BizDocumentVersion::getVersion, version).last("LIMIT 1"));
        } else if (StringUtils.hasText(doc.getFilePath())) {
            target = versionMapper.selectOne(new LambdaQueryWrapper<BizDocumentVersion>()
                    .eq(BizDocumentVersion::getDocumentId, id)
                    .orderByDesc(BizDocumentVersion::getVersion).last("LIMIT 1"));
        }
        if (target == null || !StringUtils.hasText(target.getFilePath())) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "文档尚未上传文件");
        }
        String key = target.getFilePath();
        if (!fileStorage.exists(key)) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "文件不存在（存储类型：" + target.getStorageType() + "）");
        }
        try (InputStream in = fileStorage.load(key)) {
            byte[] data = in.readAllBytes();
            String ext = "";
            int dot = key.lastIndexOf('.');
            if (dot >= 0) {
                ext = key.substring(dot);
            }
            String base = StringUtils.hasText(doc.getName()) ? doc.getName() : "document";
            String filename = base.endsWith(ext) ? base : base + ext;
            String contentType = StringUtils.hasText(target.getFileType()) && target.getFileType().contains("/")
                    ? target.getFileType() : "application/octet-stream";
            return new FileDownload(filename, data, contentType);
        } catch (IOException e) {
            throw new BizException(ResultCode.SERVER_ERROR, "文件读取失败：" + e.getMessage());
        }
    }

    @Override
    public void publish(Long id) {
        BizDocument doc = getDoc(id);
        if (doc.getCurrentVersion() == null || doc.getCurrentVersion() <= 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "请先上传文件后再发布");
        }
        BizDocument update = new BizDocument();
        update.setId(id);
        update.setStatus(1);
        documentMapper.updateById(update);
    }

    @Override
    public void archive(Long id) {
        getDoc(id);
        BizDocument update = new BizDocument();
        update.setId(id);
        update.setStatus(2);
        documentMapper.updateById(update);
    }

    @Override
    public void review(Long id, CollabDto.ReviewReq req) {
        getDoc(id);
        if (!"APPROVED".equals(req.getReviewStatus()) && !"REJECTED".equals(req.getReviewStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR, "审核结果只能为 APPROVED 或 REJECTED");
        }
        BizDocument update = new BizDocument();
        update.setId(id);
        update.setReviewStatus(req.getReviewStatus());
        update.setReviewComment(req.getReviewComment());
        update.setReviewerId(LoginHelper.getUserId());
        update.setReviewedAt(LocalDateTime.now());
        documentMapper.updateById(update);
    }

    @Override
    public List<BizDocumentChangeNotice> notices(Long id) {
        return noticeMapper.selectList(new LambdaQueryWrapper<BizDocumentChangeNotice>()
                .eq(BizDocumentChangeNotice::getUserId, LoginHelper.getUserId())
                .orderByDesc(BizDocumentChangeNotice::getId));
    }

    @Override
    public void markNoticesRead(Long id) {
        noticeMapper.update(null, new LambdaUpdateWrapper<BizDocumentChangeNotice>()
                .eq(BizDocumentChangeNotice::getUserId, LoginHelper.getUserId())
                .eq(BizDocumentChangeNotice::getDocumentId, id)
                .eq(BizDocumentChangeNotice::getIsRead, 0)
                .set(BizDocumentChangeNotice::getIsRead, 1));
    }

    private BizDocument getDoc(Long id) {
        BizDocument doc = documentMapper.selectById(id);
        BizException.notNull(doc, ResultCode.DATA_NOT_EXIST);
        return doc;
    }
}