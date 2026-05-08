package com.example.jiangli_app.storage;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 实验3(1)：基于内部存储的操作日志
 * 记录所有关键操作（登录、注册、增删改、审批）
 */
public class LogUtil {

    private static final String LOG_FILENAME = "operation_log.txt";

    /** 追加一条日志 */
    public static void append(Context context, String action, String detail) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                .format(new Date());
        String entry = "[" + timestamp + "] " + action + " | " + detail + "\n";
        FileOutputStream fos = null;
        OutputStreamWriter osw = null;
        try {
            fos = context.openFileOutput(LOG_FILENAME, Context.MODE_APPEND);
            osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            osw.write(entry);
            osw.flush();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try { if (osw != null) osw.close(); } catch (Exception ignored) {}
            try { if (fos != null) fos.close(); } catch (Exception ignored) {}
        }
    }

    /** 读取全部日志 */
    public static String readAll(Context context) {
        StringBuilder sb = new StringBuilder();
        FileInputStream fis = null;
        BufferedReader reader = null;
        try {
            fis = context.openFileInput(LOG_FILENAME);
            reader = new BufferedReader(new InputStreamReader(fis, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        } catch (Exception e) {
            return "（暂无操作日志）";
        } finally {
            try { if (reader != null) reader.close(); } catch (Exception ignored) {}
            try { if (fis != null) fis.close(); } catch (Exception ignored) {}
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? "（暂无操作日志）" : result;
    }

    /** 导出日志到外部存储 */
    public static String exportToExternal(Context context) {
        String log = readAll(context);
        FileOutputStream fos = null;
        OutputStreamWriter osw = null;
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) return "外部存储不可用";
            File file = new File(dir, "operation_log_export.txt");
            fos = new FileOutputStream(file);
            osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            osw.write(log);
            osw.flush();
            return "日志已导出到：" + file.getAbsolutePath();
        } catch (Exception e) {
            return "导出失败：" + e.getMessage();
        } finally {
            try { if (osw != null) osw.close(); } catch (Exception ignored) {}
            try { if (fos != null) fos.close(); } catch (Exception ignored) {}
        }
    }

    public static String getLogPath(Context context) {
        return new File(context.getFilesDir(), LOG_FILENAME).getAbsolutePath();
    }
}
