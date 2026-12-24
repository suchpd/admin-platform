package com.company.admin.framework.storage;

import java.io.InputStream;
import java.util.List;

/**
 * 文件存储抽象。业务代码只依赖该接口，local / minio 通过 admin.file.storage-type 切换。
 * <p>key 为相对对象键，如 pm/202612/xxxx.docx，不允许以 / 开头或包含 ..。</p>
 */
public interface FileStorage {

    /** 当前生效的存储类型：local / minio */
    String type();

    void store(String key, InputStream in, long size, String contentType);

    /** 读取对象流，调用方负责关闭 */
    InputStream load(String key);

    FileObject stat(String key);

    boolean exists(String key);

    void delete(String key);

    /** 同存储内复制（恢复版本使用） */
    void copy(String sourceKey, String targetKey);

    /** 列出指定前缀下的全部对象键 */
    List<String> listKeys(String prefix);
}