package com.placement.portal.controller;

import org.springframework.data.domain.Page;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

// One page of a list, plus what the pager needs to build its links.
// "query" holds the other filters (already URL-encoded, ending with &) so they are kept
// when moving between pages.
public record Paged<T>(List<T> items, int page, int size, long total, String baseUrl, String query) {

    public static <T> Paged<T> of(List<T> all, int page, int size, String baseUrl, String query) {
        int pages = Math.max(1, (int) Math.ceil(all.size() / (double) size));
        int current = Math.min(Math.max(page, 1), pages);
        int from = (current - 1) * size;
        return new Paged<>(all.subList(from, Math.min(from + size, all.size())), current, size, all.size(), baseUrl, query);
    }

    public static <T> Paged<T> ofPage(Page<T> page, String baseUrl, String query) {
        return new Paged<>(page.getContent(), page.getNumber() + 1, page.getSize(), page.getTotalElements(), baseUrl, query);
    }

    // params("q", "java", "sort", null) -> "q=java&" (blank values are left out)
    public static String params(Object... keyValues) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 1 < keyValues.length; i += 2) {
            Object value = keyValues[i + 1];
            if (value != null && !value.toString().isBlank()) {
                sb.append(keyValues[i]).append('=')
                        .append(URLEncoder.encode(value.toString(), StandardCharsets.UTF_8)).append('&');
            }
        }
        return sb.toString();
    }

    public int pages() {
        return Math.max(1, (int) Math.ceil(total / (double) size));
    }

    public long from() {
        return total == 0 ? 0 : (long) (page - 1) * size + 1;
    }

    public long to() {
        return Math.min((long) page * size, total);
    }

    public boolean hasPrevious() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < pages();
    }

    public String url(int n) {
        return baseUrl + "?" + query + "page=" + n;
    }

    // The same filters without a page number (for export links)
    public String filters() {
        return query.endsWith("&") ? query.substring(0, query.length() - 1) : query;
    }

    // Page numbers to show: the first, the last and two either side of the current one (0 = "...")
    public List<Integer> window() {
        List<Integer> numbers = new ArrayList<>();
        int last = pages();
        for (int n = 1; n <= last; n++) {
            if (n == 1 || n == last || Math.abs(n - page) <= 2) {
                numbers.add(n);
            } else if (!numbers.isEmpty() && numbers.get(numbers.size() - 1) != 0) {
                numbers.add(0);
            }
        }
        return numbers;
    }
}
