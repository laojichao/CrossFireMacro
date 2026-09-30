package org.example.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

/**
 * Gson JSON 序列化/反序列化工具类。
 * 封装了 Google Gson 库，提供将 Java 对象写入 JSON 文件和从 JSON 文件读取对象的静态方法。
 * 统一使用 UTF-8 编码（FileWriter/FileReader 使用平台默认编码，在中文 Windows 上是 GBK，
 * 配置文件跨环境读写时会乱码），并使用 try-with-resources 确保文件流正确关闭。
 *
 * @author lao
 * @since 2023/12/4
 */
public class GsonUtils {

    /** Gson 实例（线程安全，可复用） */
    private static final Gson gson = new GsonBuilder().create();

    /**
     * 将 Java 对象序列化为 JSON 并写入文件。
     * 使用 try-with-resources 自动关闭文件流，防止资源泄漏。
     *
     * @param filePath 目标文件路径
     * @param object   要序列化的 Java 对象
     * @throws IOException 文件写入失败时抛出
     */
    public static void write(String filePath, Object object) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(filePath), StandardCharsets.UTF_8))) {
            gson.toJson(object, object.getClass(), writer);
        }
    }

    /**
     * 从 JSON 文件反序列化为 Java 对象。
     * 使用 try-with-resources 自动关闭文件流，防止资源泄漏。
     *
     * @param filePath JSON 文件路径
     * @param classOfT 目标对象的 Class 类型
     * @param <T>      目标对象类型
     * @return 反序列化后的 Java 对象
     * @throws IOException 文件读取失败时抛出
     */
    public static <T> T read(String filePath, Class<T> classOfT) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(filePath), StandardCharsets.UTF_8))) {
            return gson.fromJson(reader, classOfT);
        }
    }
}
