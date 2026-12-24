package com.company.admin.collab.service;

import com.company.admin.collab.domain.BizDocument;
import com.company.admin.collab.domain.BizDocumentChangeNotice;
import com.company.admin.collab.domain.BizDocumentVersion;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.common.core.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档服务。
 */
public interface DocumentService {

    record FileDownload(String filename, byte[] data, String contentType) {
    }

    PageResult<BizDocument> page(CollabDto.DocumentQuery query);

    BizDocument detail(Long id);

    Long createMeta(CollabDto.DocumentSaveReq req);

    void updateMeta(Long id, CollabDto.DocumentSaveReq req);

    void delete(Long id);

    BizDocumentVersion uploadVersion(Long id, MultipartFile file, String note);

    List<BizDocumentVersion> versions(Long id);

    BizDocumentVersion restoreVersion(Long id, Long versionId);

    FileDownload download(Long id, Integer version);

    void publish(Long id);

    void archive(Long id);

    void review(Long id, CollabDto.ReviewReq req);

    List<BizDocumentChangeNotice> notices(Long id);

    void markNoticesRead(Long id);
}