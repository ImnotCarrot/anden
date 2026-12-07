package dev.anden.gtfs.statics;

import de.siegmar.fastcsv.writer.CsvWriter;
import de.siegmar.fastcsv.writer.LineDelimiter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import org.postgresql.PGConnection;
import org.postgresql.copy.PGCopyOutputStream;

/**
 * Streams rows into PostgreSQL with {@code COPY ... FROM STDIN (FORMAT csv)}. A {@code null} is
 * written as an unquoted empty field, which COPY reads as NULL.
 */
final class CopyWriter implements AutoCloseable {

  private final Writer out;
  private final CsvWriter csv;
  private int rows;

  CopyWriter(PGConnection connection, String table, String columns) throws SQLException {
    PGCopyOutputStream stream =
        new PGCopyOutputStream(
            connection, "COPY " + table + " (" + columns + ") FROM STDIN (FORMAT csv)");
    this.out = new OutputStreamWriter(stream, StandardCharsets.UTF_8);
    this.csv = CsvWriter.builder().lineDelimiter(LineDelimiter.LF).build(out);
  }

  void row(Object... values) {
    String[] fields = new String[values.length];
    for (int i = 0; i < values.length; i++) {
      fields[i] = values[i] == null ? "" : values[i].toString();
    }
    csv.writeRecord(fields);
    rows++;
  }

  int rows() {
    return rows;
  }

  @Override
  public void close() {
    try {
      csv.close();
    } catch (IOException e) {
      throw new UncheckedIOException("COPY failed", e);
    }
  }
}
