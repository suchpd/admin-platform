package com.company.admin.framework.storage;

/**
 * 对象元信息。
 */
public record FileObject(String key, long size, String contentType, boolean exists) {

    public static FileObject missing(String key) {
        return new FileObject(key, 0L, null, false);
    }
}