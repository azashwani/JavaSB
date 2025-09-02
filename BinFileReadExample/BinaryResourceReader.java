import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class BinaryResourceReader {

    private final RandomAccessFile raf;

    /**
     * Loads a binary resource from inside the JAR into a temp file
     * so we can use RandomAccessFile for offset-based reads.
     *
     * @param resourcePath path inside the JAR (e.g., "/data/myfile.bin")
     * @throws IOException if resource not found or file access fails
     */
    public BinaryResourceReader(String resourcePath) throws IOException {
        // Extract resource from JAR
        InputStream in = getClass().getResourceAsStream(resourcePath);
        if (in == null) {
            throw new FileNotFoundException("Resource not found in JAR: " + resourcePath);
        }

        // Copy to a temp file
        Path tempFile = Files.createTempFile("resource-", ".bin");
        tempFile.toFile().deleteOnExit(); // cleanup on JVM exit
        try (OutputStream out = Files.newOutputStream(tempFile)) {
            in.transferTo(out);
        }

        // Open for random access
        this.raf = new RandomAccessFile(tempFile.toFile(), "r");
    }

    private static void printHexDump(byte[] data) {
        int offset = 0;
        int rowWidth = 16; // bytes per line
    
        while (offset < data.length) {
            // Print the offset
            System.out.printf("%08X  ", offset);
    
            // Print hex values
            for (int i = 0; i < rowWidth; i++) {
                if (offset + i < data.length) {
                    System.out.printf("%02X ", data[offset + i]);
                } else {
                    System.out.print("   "); // padding for short lines
                }
                if (i == 7) System.out.print(" "); // extra space in the middle
            }
            System.out.println("");
            // Print ASCII representation
            /*System.out.print(" |");
            for (int i = 0; i < rowWidth && offset + i < data.length; i++) {
                byte b = data[offset + i];
                char c = (b >= 32 && b <= 126) ? (char) b : '.';
                System.out.print(c);
            }
            System.out.println("|");*/
    
            offset += rowWidth;
        }
    }

    /**
     * Reads bytes from the resource at a specific offset.
     *
     * @param offset byte offset
     * @param length number of bytes
     * @return byte[] containing the data
     * @throws IOException if read fails
     */
    public byte[] read(long offset, int length) throws IOException {
        if (offset >= raf.length()) {
            throw new IOException("Offset exceeds file size");
        }

        raf.seek(offset);
        byte[] buffer = new byte[length];
        int bytesRead = raf.read(buffer, 0, length);

        if (bytesRead < length) {
            byte[] actual = new byte[bytesRead];
            System.arraycopy(buffer, 0, actual, 0, bytesRead);
            return actual;
        }
        return buffer;
    }

    public void close() throws IOException {
        raf.close();
    }

    // Example usage
    public static void main(String[] args) {
        try {
            BinaryResourceReader reader = new BinaryResourceReader("/data/meta/metaData.bin");

            byte[] chunk1 = reader.read(0, 8);
            System.out.println("Read " + chunk1.length + " bytes.");
            printHexDump(chunk1);

            byte[] chunk2 = reader.read(0x3f8, 8);
            System.out.println("Read " + chunk2.length + " bytes.");
            printHexDump(chunk2);

            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
