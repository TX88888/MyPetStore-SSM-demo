package org.csu.mypetstore.dto;

import org.csu.mypetstore.enums.ProductSort;
import org.csu.mypetstore.enums.ProductType;
import org.csu.mypetstore.exception.BadRequestException;

public record CategoryPageParams(
        Long categoryId,
        ProductType productType,
        String keyword,
        ProductSort sort,
        int page,
        int pageSize) {

    public static final int DEFAULT_PAGE_SIZE = 6;
    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_KEYWORD_LENGTH = 120;

    public static CategoryPageParams parse(String categoryId,
                                           String productType,
                                           String keyword,
                                           String sort,
                                           String page,
                                           String pageSize) {
        return new CategoryPageParams(
                parseCategoryId(categoryId),
                ProductType.fromParam(productType),
                normalizeKeyword(keyword),
                ProductSort.fromParam(sort),
                parsePage(page),
                parsePageSize(pageSize));
    }

    private static Long parseCategoryId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        long value;
        try {
            value = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            throw new BadRequestException("categoryId 格式非法");
        }
        if (value <= 0) {
            throw new BadRequestException("categoryId 格式非法");
        }
        return value;
    }

    private static String normalizeKeyword(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.codePointCount(0, trimmed.length()) > MAX_KEYWORD_LENGTH) {
            throw new BadRequestException("keyword 最长 120 字符");
        }
        return trimmed;
    }

    private static int parsePage(String raw) {
        if (raw == null || raw.isBlank()) {
            return 1;
        }
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BadRequestException("page 必须为整数");
        }
        return Math.max(value, 1);
    }

    private static int parsePageSize(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_PAGE_SIZE;
        }
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BadRequestException("pageSize 必须为整数");
        }
        if (value < 1 || value > MAX_PAGE_SIZE) {
            throw new BadRequestException("pageSize 只允许 1—50");
        }
        return value;
    }
}
