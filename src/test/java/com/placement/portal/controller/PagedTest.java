package com.placement.portal.controller;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PagedTest {

    private final List<Integer> hundred = IntStream.rangeClosed(1, 100).boxed().toList();

    @Test
    void slicesThePageAndClampsOutOfRangeNumbers() {
        Paged<Integer> p = Paged.of(hundred, 3, 20, "/x", "");
        assertEquals(List.of(41, 42), p.items().subList(0, 2));
        assertEquals(41, p.from());
        assertEquals(60, p.to());
        assertEquals(5, Paged.of(hundred, 99, 20, "/x", "").page());
        assertEquals(1, Paged.of(hundred, -4, 20, "/x", "").page());
        Paged<Integer> empty = Paged.of(List.of(), 1, 20, "/x", "");
        assertEquals(0, empty.from());
        assertFalse(empty.hasNext());
    }

    @Test
    void keepsFiltersInPageLinks() {
        String query = Paged.params("q", "java & spring", "status", null, "sort", "");
        assertEquals("q=java+%26+spring&", query);
        Paged<Integer> p = Paged.of(hundred, 1, 20, "/admin/applications", query);
        assertEquals("/admin/applications?q=java+%26+spring&page=2", p.url(2));
        assertEquals("q=java+%26+spring", p.filters());
    }

    @Test
    void windowShowsEllipsesBetweenFarPages() {
        Paged<Integer> p = Paged.of(hundred, 6, 5, "/x", ""); // 20 pages
        assertEquals(List.of(1, 0, 4, 5, 6, 7, 8, 0, 20), p.window());
        assertTrue(p.hasPrevious());
    }
}
