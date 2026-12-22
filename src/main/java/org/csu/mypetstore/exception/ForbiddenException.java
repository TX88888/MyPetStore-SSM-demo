package org.csu.mypetstore.exception;

/**
 * 权限不足或表单防护校验失败，由 Web 层转换为 403 页面。
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
