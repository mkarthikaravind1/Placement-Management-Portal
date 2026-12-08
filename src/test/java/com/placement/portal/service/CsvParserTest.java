package com.placement.portal.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvParserTest {

    @Test
    void handlesQuotesCommasNewLinesAndBlankLines() {
        String csv = "\uFEFFa,b,c\r\n1,\"x, y\",\"say \"\"hi\"\"\"\r\n\r\n2,\"two\nlines\",3\n4,,";
        List<CsvParser.Row> rows = CsvParser.parse(csv);
        assertEquals(4, rows.size());
        assertEquals(List.of("a", "b", "c"), rows.get(0).cells());
        assertEquals(List.of("1", "x, y", "say \"hi\""), rows.get(1).cells());
        assertEquals(List.of("2", "two\nlines", "3"), rows.get(2).cells());
        assertEquals(4, rows.get(2).line(), "the blank line still counts");
        assertEquals(List.of("4", "", ""), rows.get(3).cells());
        assertEquals(6, rows.get(3).line());
    }

    @Test
    void emptyInputHasNoRows() {
        assertEquals(0, CsvParser.parse("").size());
        assertEquals(0, CsvParser.parse(null).size());
    }
}
