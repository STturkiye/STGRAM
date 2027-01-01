package ni.shikatu.re_extera.utils;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Lossless Binary JPEG Metadata (EXIF / XMP / IPTC / COM) Inspector & Stripper (13.2.2.47).
 *  - Strips APP1 (0xFFE1: EXIF GPS, camera model, date/time, XMP),
 *    APP13 (0xFFED: IPTC/Photoshop), and COM (0xFFFE: comments) markers.
 *  - Preserves JPEG entropy-coded image stream byte-for-byte (zero re-encoding, zero quality loss).
 *  - Safe, offline, capped memory guard for low-RAM devices.
 */
public final class ExifCleanerHelper {
    private static final int MAX_JPEG_BYTES = 24 * 1024 * 1024;

    public static final class StripResult {
        public final boolean isJpeg;
        public final long originalBytes;
        public final long cleanedBytes;
        public final long removedMetadataBytes;
        public final int removedSegments;

        public StripResult(boolean isJpeg, long orig, long cleaned, long removed, int segs) {
            this.isJpeg = isJpeg;
            this.originalBytes = orig;
            this.cleanedBytes = cleaned;
            this.removedMetadataBytes = removed;
            this.removedSegments = segs;
        }
    }

    private ExifCleanerHelper() {}

    public static StripResult inspectFile(File src) throws IOException {
        if (src == null || !src.exists() || !src.isFile() || src.length() > MAX_JPEG_BYTES) {
            return new StripResult(false, src != null ? src.length() : 0L, 0L, 0L, 0);
        }
        byte[] data = readAll(src);
        return processBytes(data, null);
    }

    public static StripResult stripToFile(File src, File dst) throws IOException {
        if (src == null || dst == null || !src.exists() || !src.isFile() || src.length() > MAX_JPEG_BYTES) {
            return new StripResult(false, src != null ? src.length() : 0L, 0L, 0L, 0);
        }
        byte[] data = readAll(src);
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        StripResult res = processBytes(data, out);
        if (!res.isJpeg) {
            return res;
        }
        FileOutputStream fos = new FileOutputStream(dst);
        try {
            fos.write(out.toByteArray());
            fos.flush();
        } finally {
            fos.close();
        }
        return res;
    }

    public static StripResult stripStream(InputStream in, File dst) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > MAX_JPEG_BYTES) {
                throw new IOException("Görsel boyutu 24 MB sınırını aşıyor");
            }
            raw.write(buf, 0, n);
        }
        byte[] data = raw.toByteArray();
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        StripResult res = processBytes(data, out);
        if (!res.isJpeg) return res;
        FileOutputStream fos = new FileOutputStream(dst);
        try {
            fos.write(out.toByteArray());
            fos.flush();
        } finally {
            fos.close();
        }
        return res;
    }

    private static StripResult processBytes(byte[] data, ByteArrayOutputStream out) {
        if (data == null || data.length < 4
                || (data[0] & 0xFF) != 0xFF || (data[1] & 0xFF) != 0xD8) {
            return new StripResult(false, data != null ? data.length : 0L, 0L, 0L, 0);
        }
        if (out != null) {
            out.write(0xFF);
            out.write(0xD8);
        }
        int pos = 2;
        long removedBytes = 0;
        int removedSegs = 0;
        long outLen = 2;

        while (pos < data.length - 1) {
            if ((data[pos] & 0xFF) != 0xFF) {
                // Unexpected non-marker; copy remainder verbatim to stay lossless
                int rem = data.length - pos;
                if (out != null) out.write(data, pos, rem);
                outLen += rem;
                break;
            }
            int marker = data[pos + 1] & 0xFF;
            if (marker == 0xFF) {
                // Fill byte
                if (out != null) out.write(0xFF);
                outLen += 1;
                pos += 1;
                continue;
            }
            if (marker == 0xDA || marker == 0xD9) {
                // Start of Scan (image data follows) or End of Image: copy verbatim
                int rem = data.length - pos;
                if (out != null) out.write(data, pos, rem);
                outLen += rem;
                break;
            }
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) {
                // Standalone markers without length
                if (out != null) out.write(data, pos, 2);
                outLen += 2;
                pos += 2;
                continue;
            }
            if (pos + 4 > data.length) {
                int rem = data.length - pos;
                if (out != null) out.write(data, pos, rem);
                outLen += rem;
                break;
            }
            int segLen = ((data[pos + 2] & 0xFF) << 8) | (data[pos + 3] & 0xFF);
            int totalSeg = 2 + segLen;
            if (segLen < 2 || pos + totalSeg > data.length) {
                int rem = data.length - pos;
                if (out != null) out.write(data, pos, rem);
                outLen += rem;
                break;
            }

            // Strip APP1 (EXIF/XMP), APP2 (ICC? Keep APP2 for color accuracy), APP12, APP13 (IPTC), COM
            boolean strip = (marker == 0xE1 || marker == 0xEC || marker == 0xED || marker == 0xFE);
            if (strip) {
                removedBytes += totalSeg;
                removedSegs += 1;
            } else {
                if (out != null) out.write(data, pos, totalSeg);
                outLen += totalSeg;
            }
            pos += totalSeg;
        }
        return new StripResult(true, data.length, outLen, removedBytes, removedSegs);
    }

    private static byte[] readAll(File f) throws IOException {
        FileInputStream fis = new FileInputStream(f);
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream((int) Math.min(f.length(), MAX_JPEG_BYTES));
            byte[] buf = new byte[16384];
            int n;
            while ((n = fis.read(buf)) != -1) {
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } finally {
            fis.close();
        }
    }
}
