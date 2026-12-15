package util;

import exception.DataAccessException;
import exception.InvalidEmployeeDataException;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StreamTokenizer;
import java.util.LinkedHashMap;
import java.util.Map;

/** Byte-stream copy and StreamTokenizer parsing. */
public final class FileUtil {
    private FileUtil() { }

    public static void copy(File source, File target) {
        target.getAbsoluteFile().getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
        } catch (IOException e) {
            throw new DataAccessException("Could not copy " + source, e);
        }
    }

    private static double number(StreamTokenizer tokens, int line) throws InvalidEmployeeDataException {
        if (tokens.ttype != StreamTokenizer.TT_NUMBER) {
            throw new InvalidEmployeeDataException("Line " + line + ": expected \"id percent\".");
        }
        return tokens.nval;
    }
}
