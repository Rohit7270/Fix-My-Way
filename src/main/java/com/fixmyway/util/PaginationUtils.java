package com.fixmyway.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class PaginationUtils {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    // Persistent properties that exist on Complaint entity
    public static final Set<String> ALLOWED_COMPLAINT_SORT_PROPERTIES = Set.of(
            "id",
            "createdAt",
            "updatedAt",
            "status",
            "severity",
            "description"
    );

    private PaginationUtils() {}

    public static Pageable buildPageable(int page, int size, String[] sortParams) {
        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be negative");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("Page size must be greater than zero");
        }
        if (size > MAX_SIZE) {
            throw new IllegalArgumentException("Page size must not exceed maximum allowed limit of " + MAX_SIZE);
        }

        Sort sort = parseAndValidateSort(sortParams);
        return PageRequest.of(page, size, sort);
    }

    public static Sort parseAndValidateSort(String[] sortParams) {
        if (sortParams == null || sortParams.length == 0) {
            return defaultSort();
        }

        // Spring MVC may split a single "?sort=property,direction" into [property, direction]
        List<String> params = new ArrayList<>();
        if (sortParams.length == 2 && !sortParams[0].contains(",") && !ALLOWED_COMPLAINT_SORT_PROPERTIES.contains(sortParams[1].trim())) {
            params.add(sortParams[0] + "," + sortParams[1]);
        } else {
            for (String param : sortParams) {
                if (param != null && !param.isBlank()) {
                    params.add(param);
                }
            }
        }

        List<Sort.Order> orders = new ArrayList<>();
        boolean hasIdOrder = false;

        for (String param : params) {
            String prop;
            Sort.Direction dir = Sort.Direction.ASC;

            if (param.contains(",")) {
                String[] parts = param.split(",");
                if (parts.length != 2) {
                    throw new IllegalArgumentException("Malformed sort expression: '" + param + "'. Expected format: 'property,direction'");
                }
                prop = parts[0].trim();
                dir = parseDirection(parts[1].trim());
            } else {
                prop = param.trim();
            }

            validateProperty(prop);
            orders.add(new Sort.Order(dir, prop));
            if ("id".equalsIgnoreCase(prop)) {
                hasIdOrder = true;
            }
        }

        if (orders.isEmpty()) {
            return defaultSort();
        }

        if (!hasIdOrder) {
            orders.add(new Sort.Order(orders.get(0).getDirection(), "id"));
        }

        return Sort.by(orders);
    }

    private static void validateProperty(String property) {
        if (property == null || property.isBlank()) {
            throw new IllegalArgumentException("Sort property must not be blank");
        }
        if (!ALLOWED_COMPLAINT_SORT_PROPERTIES.contains(property)) {
            throw new IllegalArgumentException("Unknown or disallowed sort property: '" + property + "'. Allowed properties are: " + ALLOWED_COMPLAINT_SORT_PROPERTIES);
        }
    }

    private static Sort.Direction parseDirection(String direction) {
        if ("asc".equalsIgnoreCase(direction)) {
            return Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(direction)) {
            return Sort.Direction.DESC;
        }
        throw new IllegalArgumentException("Invalid sort direction: '" + direction + "'. Must be 'asc' or 'desc'");
    }

    private static Sort defaultSort() {
        return Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"));
    }
}
