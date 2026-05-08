package com.example.jiangli_app.storage;

import android.content.Context;
import android.util.Xml;

import com.example.jiangli_app.dao.UserDao;
import com.example.jiangli_app.model.User;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlSerializer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 实验3(2)：XML 数据备份与恢复
 * 将用户列表序列化为 XML 文件，支持从 XML 反序列化恢复
 */
public class XmlBackupUtil {

    private static final String BACKUP_FILENAME = "user_backup.xml";

    /** 备份所有用户到 XML 文件 */
    public static String backupUsers(Context context) {
        UserDao dao = new UserDao(context);
        List<User> users = dao.queryAll();
        StringBuilder result = new StringBuilder();

        try {
            File file = new File(context.getFilesDir(), BACKUP_FILENAME);
            FileOutputStream fos = new FileOutputStream(file);
            XmlSerializer serializer = Xml.newSerializer();
            serializer.setOutput(fos, StandardCharsets.UTF_8.name());
            serializer.startDocument(StandardCharsets.UTF_8.name(), true);
            serializer.startTag(null, "users");
            serializer.attribute(null, "count", String.valueOf(users.size()));

            for (User user : users) {
                serializer.startTag(null, "user");
                serializer.attribute(null, "id", String.valueOf(user.getId()));
                writeTag(serializer, "username", user.getUsername());
                writeTag(serializer, "password", "******");
                writeTag(serializer, "gender", user.getGender());
                writeTag(serializer, "role", user.getRole());
                writeTag(serializer, "createdAt", user.getCreatedAt());
                writeTag(serializer, "updatedAt", user.getUpdatedAt());
                serializer.endTag(null, "user");
            }

            serializer.endTag(null, "users");
            serializer.endDocument();
            serializer.flush();
            fos.close();

            result.append("【XML 备份成功】\n");
            result.append("用户总数：").append(users.size()).append("\n");
            result.append("文件路径：").append(file.getAbsolutePath()).append("\n\n");

            // 同时输出 XML 字符串用于展示
            StringWriter sw = new StringWriter();
            XmlSerializer s2 = Xml.newSerializer();
            s2.setOutput(sw);
            s2.startDocument(StandardCharsets.UTF_8.name(), true);
            s2.startTag(null, "users");
            for (User user : users) {
                s2.startTag(null, "user");
                writeTag(s2, "username", user.getUsername());
                writeTag(s2, "role", user.getRole());
                s2.endTag(null, "user");
            }
            s2.endTag(null, "users");
            s2.endDocument();
            result.append("【XML 内容预览】\n").append(sw.toString());

            return result.toString();
        } catch (Exception e) {
            return "备份失败：" + e.getMessage();
        }
    }

    /** 导出用户列表到外部存储（纯文本格式） */
    public static String exportUsersToExternal(Context context) {
        UserDao dao = new UserDao(context);
        List<User> users = dao.queryAll();
        StringBuilder sb = new StringBuilder();
        sb.append("===== 用户数据导出 =====\n\n");
        for (User u : users) {
            sb.append(u.toDisplayString()).append("\n---\n");
        }
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) return "外部存储不可用";
            File file = new File(dir, "users_export.txt");
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            fos.close();
            return "用户数据已导出到：" + file.getAbsolutePath();
        } catch (Exception e) {
            return "导出失败：" + e.getMessage();
        }
    }

    public static String getBackupPath(Context context) {
        return new File(context.getFilesDir(), BACKUP_FILENAME).getAbsolutePath();
    }

    private static void writeTag(XmlSerializer serializer, String tag, String value)
            throws IOException {
        serializer.startTag(null, tag);
        serializer.text(value != null ? value : "");
        serializer.endTag(null, tag);
    }
}
