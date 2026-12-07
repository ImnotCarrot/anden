package dev.anden.gtfs.statics;

import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.CsvRecord;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Streams the rows of one file of a GTFS zip without extracting it. Renfe pads every value (header
 * included) with trailing spaces, so names and values are stripped; an empty value is returned as
 * {@code null}.
 */
final class GtfsTable {

  private GtfsTable() {}

  /** Calls {@code action} for every row of {@code fileName}; fails if the file is missing. */
  static void forEach(ZipFile zip, String fileName, Consumer<Row> action) {
    if (!forEachIfPresent(zip, fileName, action)) {
      throw new GtfsFormatException("Missing required file " + fileName);
    }
  }

  /** Like {@link #forEach} for optional files; returns whether the file exists. */
  static boolean forEachIfPresent(ZipFile zip, String fileName, Consumer<Row> action) {
    ZipEntry entry = zip.getEntry(fileName);
    if (entry == null) {
      return false;
    }
    try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8);
        CsvReader<CsvRecord> csv = CsvReader.builder().ofCsvRecord(reader)) {
      Iterator<CsvRecord> records = csv.iterator();
      if (!records.hasNext()) {
        return true;
      }
      Map<String, Integer> columns = header(records.next());
      long line = 1;
      while (records.hasNext()) {
        line++;
        CsvRecord record = records.next();
        if (record.getFieldCount() == 1 && record.getField(0).isBlank()) {
          continue;
        }
        action.accept(new Row(fileName, line, columns, record));
      }
      return true;
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read " + fileName, e);
    }
  }

  private static Map<String, Integer> header(CsvRecord record) {
    Map<String, Integer> columns = new HashMap<>();
    for (int i = 0; i < record.getFieldCount(); i++) {
      columns.put(record.getField(i).replace("﻿", "").strip(), i);
    }
    return columns;
  }

  /** One row, with values looked up by column name. */
  static final class Row {
    private final String fileName;
    private final long line;
    private final Map<String, Integer> columns;
    private final CsvRecord record;

    private Row(String fileName, long line, Map<String, Integer> columns, CsvRecord record) {
      this.fileName = fileName;
      this.line = line;
      this.columns = columns;
      this.record = record;
    }

    /** Stripped value, or {@code null} if the column is absent or empty. */
    String get(String column) {
      Integer index = columns.get(column);
      if (index == null || index >= record.getFieldCount()) {
        return null;
      }
      String value = record.getField(index).strip();
      return value.isEmpty() ? null : value;
    }

    /** Value exactly as in the file, padding included; {@code null} if the column is absent. */
    String raw(String column) {
      Integer index = columns.get(column);
      return index == null || index >= record.getFieldCount() ? null : record.getField(index);
    }

    String required(String column) {
      return Optional.ofNullable(get(column))
          .orElseThrow(() ->
              new GtfsFormatException(
                  fileName + " line " + line + ": missing value for " + column));
    }

    String location() {
      return fileName + " line " + line;
    }
  }
}
