import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.zip.GZIPInputStream;

public final class WaferMapReader {
    private static final int HEADER_SIZE = 72;
    private static final int DATA_OFFSET_FIELD = 32;
    private static final int DATA_SIZE_FIELD = 36;
    private static final int MAX_BINARY_SIZE = 16 * 1024 * 1024; // 16 MiB

    private static final String SQL = """
            SELECT MAP_GZIP
            FROM WAFER_MAPS
            WHERE PCODE = ?
              AND LOT_ID = ?
              AND SLOT_NO = ?
            """;

    public static byte[] loadWaferData(
            Connection connection, String pcode, String lot, int slot)
            throws SQLException, IOException {

        byte[] binary;

        try (PreparedStatement statement = connection.prepareStatement(SQL)) {
            statement.setString(1, pcode);
            statement.setString(2, lot);
            statement.setInt(3, slot);

            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IOException("找不到對應的 Wafer Map");
                }

                // 在 ResultSet 還開著時讀取並解壓 BLOB。
                try (InputStream blobStream = rs.getBinaryStream("MAP_GZIP")) {
                    if (blobStream == null) {
                        throw new IOException("MAP_GZIP 欄位為 NULL");
                    }

                    try (GZIPInputStream gzip = new GZIPInputStream(blobStream)) {
                        // 多讀 1 byte，才能判斷解壓後是否超出上限。
                        binary = gzip.readNBytes(MAX_BINARY_SIZE + 1);
                    }
                }
            }
        }

        if (binary.length > MAX_BINARY_SIZE) {
            throw new IOException("解壓後的 binary 超過 16 MiB");
        }

        return readDataSection(binary);
    }

    private static byte[] readDataSection(byte[] binary) throws IOException {
        if (binary.length < HEADER_SIZE) {
            throw new IOException("Binary header 不足 72 bytes");
        }

        ByteBuffer buffer = ByteBuffer.wrap(binary)
                .order(ByteOrder.LITTLE_ENDIAN);

        long dataOffset =
                Integer.toUnsignedLong(buffer.getInt(DATA_OFFSET_FIELD));
        long dataSize =
                Integer.toUnsignedLong(buffer.getInt(DATA_SIZE_FIELD));

        if (dataOffset < HEADER_SIZE || dataOffset + dataSize > buffer.limit()) {
            throw new IOException("資料區段超出 binary 範圍，offset=" + dataOffset
                    + "，size=" + dataSize
                    + "，binary 大小=" + binary.length);
        }

        byte[] data = new byte[(int) dataSize];
        buffer.position((int) dataOffset);
        buffer.get(data);
        return data;
    }
}
