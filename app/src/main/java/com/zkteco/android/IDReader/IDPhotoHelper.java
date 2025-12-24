package com.zkteco.android.IDReader;

import android.graphics.Bitmap;
import android.graphics.Matrix;


/**
 * Created by scarx on 2015/12/3.
 */
public class IDPhotoHelper {
    public static Bitmap Bgr2Bitmap(byte[] bgrbuf) {
        int width = WLTService.imgWidth;
        int height = WLTService.imgHeight;
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565);
        int row = 0, col = width - 1;
        for (int i = bgrbuf.length - 1; i >= 3; i -= 3) {
            int color = bgrbuf[i] & 0xFF;
            color += (bgrbuf[i - 1] << 8) & 0xFF00;
            color += ((bgrbuf[i - 2]) << 16) & 0xFF0000;
            bmp.setPixel(col--, row, color);
            if (col < 0) {
                col = width - 1;
                row++;
            }
        }
        return bmp;
    }
    

    /**
     * 缩放图片 Zoom picture
     *
     * @param bm
     * @param newWidth
     * @param newHeight
     * @return Bitmap
     */
    public static Bitmap scaleImage(Bitmap bm, int newWidth, int newHeight) {
        if (bm == null) {
            return null;
        }
        int width=bm.getWidth ();
        int height=bm.getHeight ();
        float scaleWidth=((float) newWidth) / width;
        float scaleHeight=((float) newHeight) / height;
        Matrix matrix=new Matrix ();
        matrix.postScale (scaleWidth, scaleHeight);
        Bitmap newbm=Bitmap.createBitmap (bm, 0, 0, width, height, matrix, true);
        if (bm != null & !bm.isRecycled ()) {
            bm.recycle ();// recycle bitmap
            bm=null;
        }
        return newbm;
    }


}
