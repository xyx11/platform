package com.micro.platform.system;

import com.alibaba.excel.EasyExcel;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the POI / EasyExcel / Hutool Excel dependency combination at runtime.
 */
class ExcelDependencyCompatibilityTest {

    @Test
    void easyExcelCanWriteAndReadXlsxWithPoiFive() {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        EasyExcel.write(output, ExportRow.class)
                .sheet("sheet1")
                .doWrite(List.of(new ExportRow("first")));

        byte[] bytes = output.toByteArray();
        assertTrue(bytes.length > 2);

        List<ExportRow> rows = EasyExcel.read(new ByteArrayInputStream(bytes))
                .head(ExportRow.class)
                .sheet()
                .doReadSync();
        assertEquals(1, rows.size());
        assertEquals("first", rows.get(0).getName());
    }

    public static class ExportRow {

        private String name;

        public ExportRow() {
        }

        public ExportRow(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
