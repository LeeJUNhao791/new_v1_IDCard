package com.example.idreader.util;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Environment;
import android.support.v4.app.ActivityCompat;
import android.support.v4.content.ContextCompat;
import android.util.Log;
import android.widget.Toast;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class FileUtils {

    private static final int REQUEST_EXTERNAL_STORAGE = 1;

    public static String saveImg(Bitmap bitmap, Context context) {
        File imgPath = context.getExternalFilesDir("idCard_img");

        Log.d("imgPath", imgPath.getPath());
        if (!imgPath.exists()) {
            imgPath.mkdir();
        }
        String fileName = "head_portrait.jpg";
        File file = new File(imgPath, fileName);
        try {
            FileOutputStream fos = new FileOutputStream(file);
            // IO stream is used to compress and save images
            boolean isSuccess = bitmap.compress(Bitmap.CompressFormat.JPEG, 60, fos);
            fos.flush();
            fos.close();
            // Insert the file into the system gallery
            //MediaStore.Images.Media.insertImage(context.getContentResolver(), file.getAbsolutePath(), fileName, null);

            // Save the image and send a broadcast notification to update the database
            Uri uri = Uri.fromFile(file);
            // context.sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, uri));

            if (isSuccess) {
                notifySystemToScan(imgPath.getPath(), context);
                return imgPath.getPath();
            } else {
                return "";
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "";
    }

    public static void notifySystemToScan(String filePath, Context context) {
        Intent intent = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE);
        File file = new File(filePath);

        Uri uri = Uri.fromFile(file);
        intent.setData(uri);
        context.sendBroadcast(intent);
    }

    /**
     * add by ljh-->Convenient for test verification
     * @param context
     * @param fileName
     * @param list
     */
    public static void saveToTxt(Context context, String fileName, List list){
        SimpleDateFormat dfTime = new SimpleDateFormat("yyyy-MM-dd_HH:MM:SS");
        String folderPath = getExternalStorageDirectory().getAbsolutePath() + "/IDCard";
        File folder = new File(folderPath);
        if (!folder.exists()){//创建文件夹
            folder.mkdir();
        }
        // 检查是否有外部存储写入权限
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            // 如果没有权限，则向用户请求权限
            ActivityCompat.requestPermissions((Activity) context,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_EXTERNAL_STORAGE);
            return;
        }

        // 检查外部存储是否可用
        if (isExternalStorageWritable()) {
            File file = new File(folder, fileName);
            FileWriter fw = null;
            BufferedWriter bw = null;
            try {
                // 创建文件
                file.createNewFile();
                // 写入数据
                fw = new FileWriter(file);
                bw = new BufferedWriter(fw);
                // 遍历列表将内容逐行写入文件中
                for (int i = 0; i < list.size(); i++) {
                    bw.write(i+"\t-->"+dfTime.format(new Date())+"-->"+list.get(i)+"ms"+"\r\n");
                }
                //bw.write(dfTime.format(new Date())+"-->"+content +"\r\n");
                bw.flush();
                fw.flush();
            } catch (IOException e) {
                e.printStackTrace();
                Toast.makeText(context, "写入文件失败", Toast.LENGTH_SHORT).show();
            } finally {
                // 关闭文件流
                if (fw != null && bw != null) {
                    try {
                        bw.close();
                        fw.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        } else {
            Toast.makeText(context, "外部存储不可用", Toast.LENGTH_SHORT).show();
        }
    }

    // 检查外部存储是否可用
    private static boolean isExternalStorageWritable() {
        String state = Environment.getExternalStorageState();
        return Environment.MEDIA_MOUNTED.equals(state);
    }

    // 获取外部存储路径
    private static File getExternalStorageDirectory() {
        return Environment.getExternalStorageDirectory();
    }
    // add end
}
