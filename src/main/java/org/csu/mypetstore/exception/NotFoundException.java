package org.csu.mypetstore.exception;

/**
 * 请求的资源不存在或不可用，由 Web 层转换为 404 页面。
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
