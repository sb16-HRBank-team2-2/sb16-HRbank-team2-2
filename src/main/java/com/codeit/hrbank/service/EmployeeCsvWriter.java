package com.codeit.hrbank.service;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

public class EmployeeCsvWriter {

    // 한 행씩 출력해 전체 직원 데이터를 하나의 문자열로 만들지 않는다.
    // 전달받은 Writer는 여러 행에 재사용하므로 호출부에서 닫는다.
    public void writeRow(Writer writer, List<String> values) throws IOException {
        boolean firstColumn = true;
        for (String value : values) {
            if (!firstColumn) {
                writer.write(',');
            }
            writer.write(escape(value));
            firstColumn = false;
        }
        writer.write("\r\n");
    }

    // 쉼표·따옴표·개행이 있는 값은 따옴표로 감싸 셀이 나뉘지 않게 한다.
    // 값 안의 큰따옴표는 두 번 써서 원래 값으로 읽을 수 있게 한다.
    private String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")
                || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}